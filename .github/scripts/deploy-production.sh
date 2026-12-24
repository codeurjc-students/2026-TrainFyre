#!/usr/bin/env bash
# Deploys a commit by moving the tag that the production server follows, and waits until the server has its version. If
# the server does not have it in time, the previous version is deployed again and the script fails.
#   GH_TOKEN=... GITHUB_REPOSITORY=<owner>/<name> COMMIT=<sha> VERSION=0.2.1 PRODUCTION_URL=https://... \
#     .github/scripts/deploy-production.sh
set -euo pipefail

: "${GITHUB_REPOSITORY:?}" "${COMMIT:?}" "${VERSION:?}"
TAG="${TAG:-production}"
PRODUCTION_URL="${PRODUCTION_URL:-}"
# The server looks at the tag every few minutes, and then it copies the database and starts the new version.
CHANGE_TIMEOUT="${CHANGE_TIMEOUT:-1200}"
# An update leaves the page without service for about half a minute.
DOWN_TIMEOUT="${DOWN_TIMEOUT:-300}"
INTERVAL="${INTERVAL:-10}"

# deploy <commit> <message>: moves the tag to a new commit that only has the folder docker/ of the given one, which is all
# that the server reads. Without the workflows, because the token of a workflow cannot move a tag to a commit where they are
# different from the current ones, and those of an older version usually are. And always a new commit, because Portainer
# ignores a tag that goes back to the last one that it deployed well. Its parent is the previous deployment.
deploy() {
  local source="$1" message="$2" repository="repos/$GITHUB_REPOSITORY/git" tree new
  tree="$(gh api --method POST "$repository/trees" --jq .sha \
    -f "tree[][path]=docker" -f "tree[][mode]=040000" -f "tree[][type]=tree" -f "tree[][sha]=$(git rev-parse "$source:docker")")"
  new="$(gh api --method POST "$repository/commits" --jq .sha -f message="$message" -f tree="$tree" ${current:+-f "parents[]=$current"})"
  if [[ -n "$current" ]]; then
    gh api --silent --method PATCH "$repository/refs/tags/$TAG" -f sha="$new" -F force=true
  else
    gh api --silent --method POST "$repository/refs" -f ref="refs/tags/$TAG" -f sha="$new"
  fi
  current="$new"
  echo "The tag $TAG is at $new: $message"
}

# version_of <commit>: the one that its Compose file starts
version_of() {
  local commit="$1"
  git show "$commit:docker/docker-compose.yml" | sed -n 's/.*IMAGE_TAG:-\([^}]*\)}.*/\1/p' | head -n 1
}

is_up() { curl -fsS --max-time 10 -o /dev/null "$PRODUCTION_URL/actuator/health" 2> /dev/null; }

running_version() {
  curl -fsS --max-time 10 "$PRODUCTION_URL/actuator/info" 2> /dev/null | jq -r '.version // empty' 2> /dev/null || true
}

# wait_for <version> <seconds that the page can be down>
wait_for() {
  local version="$1" down_timeout="$2" start=$SECONDS last_up=$SECONDS
  while ((SECONDS - start < CHANGE_TIMEOUT)); do
    if is_up; then
      last_up=$SECONDS
      if [[ "$(running_version)" == "$version" ]]; then
        echo "$PRODUCTION_URL has version $version"
        return 0
      fi
    elif ((SECONDS - last_up >= down_timeout)); then
      echo "$PRODUCTION_URL has not answered for $down_timeout seconds"
      return 1
    fi
    sleep "$INTERVAL"
  done
  echo "$PRODUCTION_URL does not have version $version after $CHANGE_TIMEOUT seconds"
  return 1
}

current="" # the commit of the tag
previous=""
previous_version=""
if git fetch --quiet --no-tags origin "refs/tags/$TAG" 2> /dev/null; then
  previous="$(git rev-parse 'FETCH_HEAD^{commit}')"
  previous_version="$(version_of "$previous")"
  current="$previous"
fi

deploy "$COMMIT" "Version $VERSION, from $COMMIT"

if [[ -z "$PRODUCTION_URL" ]]; then
  echo "::warning::The variable PRODUCTION_URL does not exist, so nothing checks that the server has version $VERSION"
  exit 0
fi
if [[ -z "$previous" ]]; then
  echo "::notice::First deployment: connect the server to the tag $TAG, as docs/EXECUTION.md explains"
  exit 0
fi

if wait_for "$VERSION" "$DOWN_TIMEOUT"; then exit 0; fi

if [[ "$previous_version" == "$VERSION" ]]; then
  echo "::error::Version $VERSION does not work in production, and there is no other one to go back to"
  exit 1
fi

deploy "$previous" "Go back to version $previous_version: $VERSION does not work in production"

if wait_for "$previous_version" "$CHANGE_TIMEOUT"; then
  echo "::error::Version $VERSION does not work in production, which is again with version $previous_version. Look at the logs of the stack"
else
  echo "::error::Production is not working: neither $VERSION nor, after going back, $previous_version. Look at the stack in Portainer"
fi
exit 1
