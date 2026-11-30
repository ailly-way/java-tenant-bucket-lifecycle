package com.example.game;

import java.io.IOException;

public final class TenantLifecycleService {
    private final InfraiClient infrai;

    public TenantLifecycleService(InfraiClient infrai) { this.infrai = infrai; }

    public ProvisionedTenant provision(String tenantId) throws IOException, InterruptedException {
        String bucket = "game-tenant-" + tenantId;
        InfraiClient.ApiResult bucketResult = infrai.createBucket(bucket, "bucket-" + tenantId);
        if (!bucketResult.ok()) throw new IllegalStateException("bucket provisioning was not accepted");
        InfraiClient.ApiResult keyResult = infrai.createKey("game-tenant-" + tenantId, "key-" + tenantId);
        if (!keyResult.ok()) throw new IllegalStateException("credential provisioning was not accepted");
        String credentialId = keyResult.value("key_id");
        return new ProvisionedTenant(tenantId, bucket, credentialId);
    }

    public void offboard(ProvisionedTenant tenant) throws IOException, InterruptedException {
        infrai.deleteBucket(tenant.bucket());
        infrai.revokeKey(tenant.credentialId());
    }

    public record ProvisionedTenant(String tenantId, String bucket, String credentialId) {}
}
