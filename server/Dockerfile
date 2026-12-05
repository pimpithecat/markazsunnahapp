FROM python:3.12-slim

WORKDIR /app
COPY server/syarah_mapper.py server/hadith_index.json.gz server/hadith_meta.json.gz ./

# Mount the resource host root at /out, e.g.
#   docker run --rm -v /srv/resources:/out markaz-syarah-mapper \
#     --out-dir /out
ENTRYPOINT ["python3", "syarah_mapper.py"]
