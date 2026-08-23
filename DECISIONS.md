# DECISIONS.md

# Architectural Decisions & Degradation Policy

**Problem 3 – No Wrong Door: Unified Resident Gateway**

## 1. Overview

The purpose of this project is to provide a single API for retrieving a unified view of resident information from the two provided source systems.

The two systems have different interfaces and different failure characteristics. The Resident Index is a paginated REST service, while the Benefits Register is a slower XML service that can occasionally return errors.

The design therefore focuses on reliability and graceful degradation rather than assuming that both services will always be available.

The main principles are:

* Partial data is better than an error page.
* A failed source must never be treated as an empty source.
* Each source is handled independently.
* Duplicate records from pagination must not appear in the final result.
* Temporary failures should be retried where appropriate.
* The API should remain easy to change if the requirements change later.


## 2. Architecture Decisions

The application uses separate layers for HTTP handling, business logic, and communication with external services.

The controller is responsible for receiving API requests and returning the appropriate HTTP response. It does not contain source-specific communication or aggregation logic.

The unified resident service contains the main application logic. It coordinates the available source adapters, combines their results, and creates the final response returned to the client.

The Resident Index adapter is responsible only for communicating with the REST service. It handles pagination and duplicate records returned across different pages.

The Benefits Register adapter is responsible only for communicating with the XML service. It handles XML parsing, timeouts, and retries for temporary failures.

Keeping the adapters independent means that a change in one source system does not require changes to the other adapter or to the main aggregation logic.

This also makes the source integrations easier to test independently.


## 3. Degradation Policy

The main degradation policy is:

> Partial data is preferable to a complete failure. Missing data is always reported explicitly and is never silently treated as empty data.

When one source fails but another source has successfully provided information, the API returns the available information together with the status of the failed source.

For example, if the Resident Index succeeds but the Benefits Register fails, the resident information is still returned. The response also indicates that the Benefits Register could not be retrieved.

An empty benefits collection must therefore not be interpreted as proof that the resident has no benefits when the Benefits Register was unavailable.


## 4. Downstream Failure Handling

### Benefits Register returns HTTP 500

The Benefits Register is known to occasionally return HTTP 500 responses.

The request is retried a limited number of times because the failure may be temporary.

If all attempts fail, the gateway returns the successfully retrieved resident information and marks the Benefits Register as unavailable.

The failure is included in the response metadata so that the caller knows that the benefits information is incomplete.

### Benefits Register times out

The XML service is intentionally slow, so the adapter uses a timeout rather than waiting indefinitely.

If the request times out, it is retried according to the configured retry policy.

If the retries are unsuccessful, the gateway returns the available resident information and reports the Benefits Register failure.

### Benefits Register connection failure

A connection failure is handled in the same way as other temporary downstream failures.

The adapter reports the failure to the aggregation layer instead of allowing the exception to cause the complete API request to fail.

### Resident Index returns HTTP 404

A 404 from the Resident Index means that the requested resident does not exist in that source.

This is different from a temporary service failure.

The API therefore returns a normal `404 Not Found` response for a resident that cannot be found.

### Resident Index becomes unavailable

The Resident Index is the source required to identify the requested resident.

If it is unavailable and no resident information can be retrieved, the API cannot provide the requested unified resident view.

In this situation the gateway returns an appropriate service-unavailable response rather than pretending that the resident does not exist.

### Both sources are available

When both sources successfully respond, the gateway returns the available resident and benefits information and marks the response as complete.


## 5. Response Status and Transparency

The API response contains information about the status of the individual sources.

The caller should be able to distinguish between:

* A source successfully returning data.
* A source being temporarily unavailable.
* A source timing out.
* A source returning an error.
* A source not being matched to the requested resident.

This is important because a missing source must not look like a successful response containing no information.

The response can therefore contain source status information and a degradation message when appropriate.

For example, if the Benefits Register cannot be reached, the response can contain the resident information from the Resident Index while clearly indicating that the benefits information was unavailable.


## 6. Retry Policy

Retries are used only for failures that may be temporary.

The Benefits Register may return HTTP 500 responses and may experience connection or timeout failures, so these failures can be retried a limited number of times.

Client errors such as `400 Bad Request` or `404 Not Found` are not retried because repeating the same request is unlikely to change the result.

Retries are bounded so that an unhealthy source cannot cause the gateway to wait indefinitely.

The retry behavior is kept inside the source adapter so that the rest of the application does not need to know how a particular source handles temporary failures.


## 7. REST Pagination and Duplicate Handling

The Resident Index is paginated and ordered by `last_contact`.

Because other processes can update records while the application is paging through the service, a record may appear on more than one page.

The adapter therefore keeps track of the resident IDs that have already been processed.

When a resident ID is encountered for the first time, the record is added to the result.

If the same ID appears again on a later page, the duplicate is ignored.

This ensures that changes to page boundaries do not result in duplicate resident records in the final unified result.

The deduplication is based on the source system's resident ID rather than on name, address, or other demographic information.


## 8. Idempotency

The unified API is primarily a read operation.

Repeated requests for the same resident do not create or modify any data.

The aggregation process also does not append duplicate records when the same source record is encountered multiple times during pagination.

As a result, repeating the same request produces the same logical unified result for the same source state.

No write operation is performed by the gateway, so there is no risk of a retried request creating duplicate records in a database.


## 9. Identity Matching

The two source systems do not share a common identifier.

For example, the Resident Index uses identifiers such as `R-10234`, while the Benefits Register uses a different reference format.

Identity matching is therefore treated as a stretch goal rather than a required part of the floor implementation.

If matching is attempted, information such as name, date of birth, address, and town can be compared after normalization.

A high-confidence match may be merged, while uncertain matches should remain separate or be explicitly flagged for review.

The system must never silently merge two records when there is a significant possibility that they belong to different people.

A false match is considered more harmful than failing to combine two records.


## 10. Caching

Caching is considered an optional improvement rather than a requirement of the core solution.

The XML service is slow, so a short-lived cache can reduce repeated calls and improve response time.

If caching is introduced, the cache must have a clearly defined expiry time.

Cached information must also be identified as cached so that the caller understands that the information may not represent the latest state of the source system.

The cache should not hide a source failure without indicating that the response came from previously retrieved data.


## 11. Circuit Breaking

Circuit breaking is also considered an optional resilience improvement.

If the Benefits Register remains unavailable for a sustained period, repeatedly calling it on every request would add unnecessary latency and increase load on an already unhealthy service.

A circuit breaker can therefore temporarily stop calls to the failing source and allow the gateway to return the available information immediately.

After a suitable recovery period, the circuit breaker can allow a test request to determine whether the source has recovered.

The circuit breaker is isolated inside the relevant source adapter so that it does not affect the other source.


## 12. No Database or Persistence Layer

A database is not required for the core problem.

The provided services are the source systems, and the unified gateway is responsible for retrieving and combining their information.

Avoiding a database keeps the solution simpler and reduces unnecessary state that would have to be maintained.

Caching, if used, is treated as temporary application state rather than the system of record.


## 13. Day Two Extensibility

The design deliberately keeps each source adapter independent. The Resident Index adapter does not depend on the Benefits Register adapter, and the Benefits Register adapter does not depend on the Resident Index adapter.

This allows a change to one source system to be handled within its adapter without requiring changes to the rest of the application.

The aggregation logic is also separated from the source-specific communication logic so that future requirements can be introduced without rewriting the existing integrations.

The exact Day Two requirement is intentionally unknown, so no assumption is made about what that change will be.


## 14. Error Handling Philosophy

Exceptions from external services should not directly become unhandled server errors.

Each adapter converts source-specific failures into information that the unified service can understand.

The aggregation layer then decides whether the failure should:

* Produce a partial response.
* Produce a not-found response.
* Produce a service-unavailable response.
* Be reported as a warning.

This keeps source-specific failure handling out of the controller and makes the behavior easier to maintain.


## 15. Summary

The most important decision in this project is to treat unreliable source systems as a normal operating condition rather than an exceptional situation.

The gateway therefore:

* Retrieves information through independent source adapters.
* Handles REST pagination correctly.
* Removes duplicate source records.
* Retries appropriate temporary failures.
* Uses timeouts to prevent indefinite waiting.
* Returns partial information when possible.
* Clearly reports unavailable sources.
* Does not silently treat failed sources as empty.
* Avoids incorrect identity merging.
* Keeps the architecture independent enough to accommodate future requirements.

The goal is not simply to combine two APIs. The goal is to provide a unified resident view that remains useful even when one of the underlying systems is having a bad day.
