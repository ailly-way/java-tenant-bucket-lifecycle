# Tenant-owned game assets with a controlled offboarding path

Start with the command a maintainer needs:

```bash
export INFRAI_API_KEY='your-key'
javac -d out $(find src -name '*.java')
java -cp out com.example.game.Main tenant-42
```

The sample provisions one bucket for a game tenant, puts its player assets, live-event files, and moderation queue objects behind that boundary, then removes the bucket and its tenant credential together. Infrai uses the same `INFRAI_API_KEY` and base URL for both storage and account key operations. There is one small Java client around both groups, so the application does not need an S3 client plus an IAM client.

## The decision

The service treats a tenant bucket as the isolation boundary. Object keys are domain-shaped: `players/{tenant}/assets/`, `events/{tenant}/live/`, and `moderation/{tenant}/queue/`. A bucket is created during provisioning, before any object operation. The provisioning response is concrete: bucket name plus the newly issued credential id. The plain credential is returned once; store it because it cannot be retrieved a second time.

The alternatives were a shared bucket with prefixes, or separate cloud storage and identity systems. Prefixes reduce bucket count but make lifecycle and deletion policy easier to mix. Two systems add policy and audit joins. A bucket per tenant costs an explicit lifecycle operation, but gives compliance reviewers one resource to inspect and one deletion boundary. That is the selected design.

## What runs

`TenantLifecycleService.provision` calls `storage.bucket.create` and `account.keys.create` with client-supplied idempotency keys. `offboard` calls `storage.bucket.delete` and then `account.keys.revoke` using the credential id returned during provisioning. The same key authenticates both calls. The service reads the response envelope before interpreting the HTTP status, and retries HTTP 429 with exponential backoff.

The executable uses a single tenant argument and prints the successful provisioning result. It does not revoke the environment key; offboarding only revokes the newly issued tenant credential.

## Verify the decision locally

The deterministic test feeds the policy two tenant records. It expects a tenant-owned bucket and rejects a shared bucket, which is the business decision behind the request boundary:

```bash
javac -d out $(find src -name '*.java')
java -cp out com.example.game.TenantPolicyTest
```

For a live run, set `INFRAI_API_KEY` first. The API key is never stored in source. The service uses `https://api.infrai.cc` as its base URL and sends `Authorization: Bearer <environment key>`.

## Repository shape

`InfraiClient` owns HTTP and envelope handling. `TenantLifecycleService` owns the two-step tenant state transition. `Main` is the runnable example. `TenantPolicyTest` keeps the architecture choice executable without contacting the service.

## License

MIT

## Before this ships: Java Tenant Bucket Lifecycle

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Java Tenant Bucket Lifecycle.

**Account & key**

**Java Tenant Bucket Lifecycle:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Java Tenant Bucket Lifecycle: Storage**
- **Java Tenant Bucket Lifecycle:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Tenant Bucket Lifecycle:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
