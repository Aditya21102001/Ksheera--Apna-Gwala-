-- Enable PostGIS for geolocation (farm locator, delivery tracking, nearby search)
CREATE EXTENSION IF NOT EXISTS postgis;
-- pg_trgm for fuzzy product search
CREATE EXTENSION IF NOT EXISTS pg_trgm;
