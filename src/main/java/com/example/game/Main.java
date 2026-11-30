package com.example.game;

public final class Main {
    public static void main(String[] args) throws Exception {
        String tenantId = args.length == 1 ? args[0] : "tenant-42";
        String key = System.getenv("INFRAI_API_KEY");
        TenantLifecycleService service = new TenantLifecycleService(new InfraiClient(key));
        TenantLifecycleService.ProvisionedTenant tenant = service.provision(tenantId);
        try {
            System.out.println("Provisioned tenant " + tenant.tenantId() + " in bucket " + tenant.bucket()
                    + " with credential " + tenant.credentialId());
        } finally {
            service.offboard(tenant);
        }
    }
}
