package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.net.URI;

/**
 * What the providers that publish their zip at a fixed address and carry the geometry of their lines have in
 * common: who they are, where the zip is, and that the shapes of the feed are read too.
 */
public abstract class GeometryGtfsStaticMapMapping implements GtfsStaticMapMapping {

    /** The tolerance, in meters, to which the paths of the lines are simplified so they draw and travel lightly. */
    protected static final double SIMPLIFICATION_TOLERANCE_METERS = 5;

    private final String provider;
    private final URI feedUri;

    protected GeometryGtfsStaticMapMapping(String provider, String feedUrl) {
        this.provider = provider;
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return provider;
    }

    @Override
    public boolean readsGeometry() {
        return true;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }
}
