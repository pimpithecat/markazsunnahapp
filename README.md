# Markaz Sunnah app resources

Static resource host for the Markaz Sunnah Android app, served from this
branch through raw.githubusercontent.com.

Layout:
- `translations/<lang>.pb.gz` — protobuf `CorpusBundle` translation payloads
- `inventory/versions/resources_versions.json` — current resource versions
- `inventory/versions/app_updates.json` — app update manifest (currently empty)

The Indonesian bundle is generated from the Markaz Sunnah hadith dataset.
The ur/bn/fr bundles are mirrored from the upstream SunnahApp inventory under
the same GPL-3.0 project terms. Update the version numbers after replacing any
file so clients pick it up.
