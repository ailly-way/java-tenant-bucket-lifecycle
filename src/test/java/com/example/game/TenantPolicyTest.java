package com.example.game;

public final class TenantPolicyTest {
    public static void main(String[] args) {
        assert TenantPolicy.ownsBucket("tenant-42", "game-tenant-tenant-42");
        assert !TenantPolicy.ownsBucket("tenant-42", "game-shared");
        System.out.println("tenant bucket policy passed");
    }
}

final class TenantPolicy {
    static boolean ownsBucket(String tenantId, String bucket) {
        return bucket.equals("game-tenant-" + tenantId);
    }
}
