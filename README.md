# Streamify

Microservice video platform: upload a video, encode it to HLS (adaptive bitrate), and stream it.

| Service | Port | Role |
|---|---|---|
| content-service | 8081 | Movie metadata (MySQL) |
| video-service | 8085 | Video upload to S3 |
| encoding-service | 8083 | HLS encoding with ffmpeg, upload to S3 |
| streaming-service | 8084 | Signed playlists and segments (Redis) |

Infra: Kafka, MySQL, Redis, Prometheus, Grafana (`compose.yaml`). Storage: S3.

## Run locally

```
docker compose up -d
```

Start each service from its folder with `./mvnw spring-boot:run`. Prometheus is at `localhost:9090`, Grafana at `localhost:3001`.

## Performance

Metrics are collected with Micrometer, scraped by Prometheus and shown in Grafana. Each encoding step is timed with `pipeline.step.duration`, tagged by step and resolution.

### v1 baseline

Run on a personal Mac with the standard `compose.yaml` (services run on the host). 3 videos uploaded and encoded, 0 failures.

Code version for these results: tag [`v1-baseline`](https://github.com/abhishekaich2000/Streamify/releases/tag/v1-baseline). To get this code, run `git checkout v1-baseline`.

![Pipeline steps](docs/images/v1-pipeline-steps.png)

| Step | v0 | v1 | Share of v1 |
|---|---|---|---|
| download_from_s3 | 35.2 s | 13.6 s | 16% |
| ffmpeg_encode (4 resolutions) | 40.9 s | 39.4 s | 47% |
| upload_hls_to_s3 | 73.2 s | 31.0 s | 37% |
| **Total per video** | **about 149 s** | **about 84 s** | |

ffmpeg time per resolution: 1080p 19.7 s, 720p 11.5 s, 360p 4.8 s, 240p 3.4 s.

![Service metrics](docs/images/v1-service-metrics.png)

### Bottlenecks

1. **ffmpeg encoding (47%).** Resolutions are encoded one after another, and the source is decoded each time. 1080p alone is half of this step. CPU reaches about 98% during each run.
2. **S3 upload (37%).** HLS files are uploaded one at a time with `putObject`.
3. **S3 download (16%).** Single-stream download of the source file.
4. **video-service response time.** About 11 s on average. Likely the S3 upload happens inside the request.

### To check

- video-service heap rises to about 390 MiB after an upload and stays there.
- The CPU panel looks system-wide (all services identical). Use `process_cpu_usage` for per-service CPU.
- Throughput is untested. Peak was 0.06 requests/second.

### Next (v2)

The main bottlenecks are ffmpeg encoding and the S3 upload and download, as listed above. I will fix these in v2 and re-measure.
