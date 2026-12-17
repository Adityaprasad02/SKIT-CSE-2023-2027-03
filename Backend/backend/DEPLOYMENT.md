# Backend deployment

Run production deployments with `SPRING_PROFILES_ACTIVE=prod`. Configure these
environment variables before starting the application:

| Variable | Purpose |
| --- | --- |
| `DATABASE_URL` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | Database user |
| `DATABASE_PASSWORD` | Database password |
| `JWT_SECRET` | UTF-8 signing key of at least 256 bits |
| `JWT_ISSUER` | JWT issuer value |
| `JWT_ACCESS_TOKEN_EXPIRATION` | Access-token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_EXPIRATION` | Refresh-token lifetime in milliseconds |
| `JWT_REFRESH_TOKEN_COOKIE_NAME` | Refresh-token cookie name |
| `JWT_COOKIE_SECURE` | Whether the refresh-token cookie requires HTTPS |
| `JWT_COOKIE_HTTP_ONLY` | Whether the refresh-token cookie is HTTP-only |
| `JWT_COOKIE_SAME_SITE` | SameSite policy for the refresh-token cookie |
| `GOOGLE_CLIENT_ID` | OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | OAuth client secret |

The production profile uses PostgreSQL, disables the H2 console, and validates
the schema rather than creating or updating it. Create the JPA schema through
the deployment's database provisioning process before rollout. Health and
readiness endpoints are available under `/actuator/health`.

## Resume processing and insights

The authenticated processing worker starts a run with
`POST /api/v1/resumes/{id}/processing`, then submits extracted skills to
`POST /api/v1/resumes/{id}/processing/result` as `{"skills":["Java","Spring"]}`.
It can report a failed run with `POST /api/v1/resumes/{id}/processing/failure`.
Analysis workers submit bounded ATS, grammar, and structure scores to
`PATCH /api/v1/analyses/{id}/result`; the analysis must already be processing.

`GET /api/v1/resumes/{id}/insights` returns the stored skill profile and latest
analysis. `POST /api/v1/resumes/{id}/insights/skill-gap` and
`POST /api/v1/jobs/matches` accept a job title and required-skills list and
compare skills case-insensitively. Job matching ranks only the authenticated
user's processed resumes. `GET /api/v1/resumes/{id}/benchmark` compares the
latest ATS score to that user's latest scores for their other resumes; it does
not expose cross-user candidate data.
