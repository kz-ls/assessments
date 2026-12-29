# Author History

An HTTP GET endpoint that returns an author's history: their `about` text followed by the titles of all their articles.
The data comes from the HackerRank mock API (`article_users` and `articles`).

Built with Kotlin, Spring Boot 4.2 and Gradle.

## Run it locally

You need JDK 25 (check with `java -version`) and internet access. Gradle is downloaded by the wrapper. On Windows, use
`gradlew.bat` in place of `./gradlew`.

```bash
git clone https://github.com/kz-ls/assessments.git
cd assessments
./gradlew bootRun
```

The app starts on port 8080 and runs until you press Ctrl+C. In another terminal:

```bash
curl 'http://localhost:8080/api/author-history?author=WisNorCan'
```

```json
["bayesian optimist","Switch from Chrome to Firefox"]
```

If port 8080 is already in use, choose another one:

```bash
./gradlew bootRun --args='--server.port=8081'
```

You can also build a standalone jar and run that:

```bash
./gradlew bootJar
java -jar build/libs/author-history-0.0.1-SNAPSHOT.jar
```

## Tests

```bash
./gradlew test
```

This runs the unit tests, plus an integration test that starts the whole app and calls it over HTTP. A local server stands in
for the HackerRank API, so that errors, timeouts and stalled responses can be tested without depending on the real one.

To check the running app against each requirement in the brief with live HackerRank data, run the acceptance script. It needs
`curl` and `jq`, prints PASS or FAIL for each check, and exits with 1 if any fail:

```bash
./scripts/acceptance-test.sh
```

If the app isn't on port 8080, set `BASE_URL`, for example `BASE_URL=http://localhost:8081 ./scripts/acceptance-test.sh`.

## How the history is built

1. The author's `about` comes first. It is skipped when null or empty.
2. Each article adds its `title`, or its `story_title` when `title` is null or empty. Articles with neither are ignored.
3. All pages of articles are fetched, based on `total_pages`.

[docs/response-comparison.md](docs/response-comparison.md) shows the original API responses next to ours for authors that
cover each of these rules.

### Request flow

```mermaid
sequenceDiagram
    actor Client
    participant Controller as Controller
    participant Service as Service
    participant ApiClient as API client
    participant API as HackerRank API
    participant Handler as Exception handler

    Client->>Controller: GET /api/author-history?author=name
    Controller->>Service: getAuthorHistory(author)

    alt author is blank
        Service-->>Handler: InvalidAuthorException
        Handler-->>Client: 400 problem details
    else every HackerRank API call succeeds
        Service->>ApiClient: findUser(author)
        ApiClient->>API: GET /article_users?username=name
        API-->>ApiClient: user, or no data
        ApiClient-->>Service: ArticleUser or null
        Note over Service: Add about, unless null or empty

        loop page 1 to total_pages, at least once
            Service->>ApiClient: getArticles(author, page)
            ApiClient->>API: GET /articles?author=name&page=n
            API-->>ApiClient: one page of articles
            ApiClient-->>Service: PagedResponse of Article
            Note over Service: Add title, or else story_title<br/>Skip the article if both are null or empty
        end

        Service-->>Controller: history
        Controller-->>Client: 200 JSON array of strings
    else a HackerRank API call fails, at any point
        ApiClient-->>Handler: ArticlesApiException subclass
        Handler-->>Client: 502, 503 or 504 problem details
    end
```

## Responses

| Status | When |
|---|---|
| 200 | Success, including an unknown author, which returns `[]` |
| 400 | The `author` parameter is missing or blank. This is our own validation, not a HackerRank API error |
| 502 | The HackerRank API returned an error status or an invalid response |
| 503 | The HackerRank API could not be reached, or its response was cut off or stalled partway |
| 504 | The HackerRank API timed out |
| 500 | Unexpected error |

Error bodies use the standard problem details format (RFC 9457).

## API spec

The OpenAPI spec, including the JSON schemas, is generated from the controller. With the app running:

- JSON: <http://localhost:8080/v3/api-docs>
- YAML: <http://localhost:8080/v3/api-docs.yaml>
- Swagger UI, to browse and try the endpoint: <http://localhost:8080/swagger-ui.html>

## Assumptions

- **An unknown author returns 200 with `[]`.** The brief doesn't say what to return when an author isn't found. The
  HackerRank API returns 200 with no data in this case, so this endpoint does the same.
- **A blank or missing `author` returns 400. This is our decision.** Neither the brief nor the HackerRank API asks for it:
  the API returns 200 with no data for a blank name, and 200 with every author's records when the parameter is missing. We
  reject the request before calling the API, because a history can't be looked up without an author. Returning `[]` would
  hide the mistake, as the caller couldn't tell it apart from an author with no history.
- **Only null or empty values are skipped.** A value containing only spaces is kept, following the wording of the brief.
- **If any API call fails, the whole request fails.** The endpoint returns an error, not a partial history. See
  [Design considerations](#design-considerations).

## Design considerations

**All or nothing instead of partial results.** A history takes several calls, so some can succeed before one fails.

- **Today:** if any call fails, we discard what was fetched and return an error. A 200 always means that every page was fetched.
- **Why not return what we have:** a partial history is an extra state that the caller would have to handle. They would need to
  track what they had received and what was missing, and a flat list of strings has no place to say so. With all or nothing, they
  either have the history or can simply send the same request again. This is safe because the endpoint only reads data.
- **The trade-off:** one failed page loses the pages that did succeed, and a new request fetches them all again. That is a small
  cost here, as the largest author in the data has only 2 pages.

**Rate limiting (429) from the HackerRank API.** We sent 100 requests, at up to about 9 per second, and saw no 429 responses
or rate-limit headers. A limit may still exist at higher volumes.

- **Today:** a 429 is handled like any other error status. The caller gets a 502 with the detail "The articles API returned
  status 429".
- **If rate limiting became a real problem:** we would give it its own exception, cache author histories to make fewer calls, and
  retry only when the wait in `Retry-After` is short enough for the caller. We left this out because we haven't seen it happen.

**Retries and circuit breaking.** Our endpoint is synchronous, so the caller is waiting while we call the HackerRank API.

- **Today:** there are no retries. A failure is returned straight away, and the status tells the caller what went wrong. By the
  time a retry succeeded, the caller might already have timed out.
- **If failures became common:** we would consider caching first. We would retry only short-lived failures, such as a lost
  connection, and only within a total time limit. If the HackerRank API stayed down, a circuit breaker would let us fail fast
  instead of making every caller wait for a timeout.

**Fetching article pages in parallel.** The first page gives `total_pages`, so the remaining pages could be fetched at the same
time to respond faster.

- **Today:** pages are fetched one at a time. Parallel calls would be overkill here, as the largest author in the data has only
  2 pages.
- **If authors had many more pages:** we would fetch them in parallel with a cap on simultaneous calls, and keep the titles in
  page order. The cap matters because sending more calls at once makes a 429 from the HackerRank API more likely.

**Caching author histories.** The service is stateless: it has no database and only passes data through. Caching suits data that
is read often and changes rarely, which is likely for author histories.

- **Today:** there is no cache. Every request calls the HackerRank API at least twice, once for the user and once per page of
  articles. This keeps the code simple and the data current.
- **If the endpoint became read-heavy:** we would cache each author's history for a limited time. Responses would be faster,
  and fewer calls would also make a 429 less likely. The trade-off is that a history could be out of date until its cache
  entry expires. An in-memory cache is enough for one instance, while several instances would need a shared one such as Redis.
  Errors should not be cached.

**Data changing while pages are being fetched.** Each page is a separate call, so the pages are not one snapshot. If articles
change between calls, a title could be missed, repeated or out of date. This applies to both sequential and parallel fetching,
although parallel fetching shortens the window.

- **Today:** we accept this and don't check for it.
- **Comparing `total` across pages** would catch most additions and removals. It would miss modified articles, and an addition
  and a removal that cancel out.
- **Comparing `ETag` values** would also catch modifications. The HackerRank API sends one for each page, so we could check
  every page again after the last one and start over if any had changed. This doubles the article calls, and it detects
  changes without preventing them.
- **Ideally,** the API would provide a version id or last modified time for the whole result set, so that every page could be
  requested from the same version. It doesn't offer this today.

**Telemetry.** A production service would need metrics and health checks, so that problems show up before users report them.

- **Today:** there are only logs, which is enough for this exercise.
- **For production:** we would add Spring Boot Actuator with Micrometer, and collect:
  - **Status code counts** for our endpoint and for the HackerRank API, to show whether errors start with us or with them. This
    would also reveal any 429s.
  - **Call durations** for both, including slow percentiles such as p95, to check whether the timeouts are set well and whether
    caching or parallel fetching is worth adding.
  - **Health checks** for the app itself. HackerRank API failures would be tracked and alerted on separately, because restarting
    our app would not fix them.

## Known limitations

These keep the solution close to the brief. The reasons, and what we would do next, are under
[Design considerations](#design-considerations).

**Response**

- It is a flat list of strings, as the brief asks, so a client can't tell whether the first item is the `about` text or a title.
  An unknown author also looks the same as one with no history: both return `[]`.
- Text is returned exactly as the HackerRank API sends it. Some `about` values contain HTML, so a web page should escape them
  before showing them.
- The whole history is returned at once. An author with thousands of articles would need a paged response.

**Calls to the HackerRank API**

- Pages are fetched one at a time, so authors with many pages take longer. The timeouts (2s to connect, 5s to respond) apply to
  each call, not to the whole request.
- There are no retries and no caching, so each request depends on the HackerRank API being available.
- A history may be inconsistent if the data changes while its pages are being fetched.
- The API has no published specification that we could find, so the models are based on the brief and on observed responses.

**Before production**

- The endpoint would need authentication and its own rate limiting, as well as metrics and health checks. The brief doesn't ask
  for these.

## AI tools used

I used Claude Code (Claude Opus 5.6) in VS Code. It scaffolded the project, wrote the code, tests and documentation, and
checked the endpoint against the live API, under my direction.

The decisions were mine, including:

- Using Kotlin and Spring Boot, starting with the happy path and the rules for `about`, `title` and `story_title`.
- Separating the code into packages, with a distinct exception for each kind of failure, a controller advice to handle them,
  unit tests for them, and logging in the service.
- Returning 400 for a blank author, and 200 with `[]` for an unknown one.
- Failing the whole request when any call fails, so callers never have to deal with a partial history.
- Publishing an API spec with JSON schemas.
- Keeping retries, parallel fetching, caching and telemetry out of this version, and accepting that data may change between
  page calls. I raised these trade-offs, and Claude helped to write them up.
