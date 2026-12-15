package cn.iocoder.yudao.module.sanitation.event.job;

import cn.iocoder.yudao.framework.quartz.core.handler.JobHandler;
import cn.iocoder.yudao.module.sanitation.event.config.IngestRelayProperties;
import cn.iocoder.yudao.module.sanitation.event.service.relay.IngestOutboxRelay;

public final class IngestOutboxRelayJob implements JobHandler {
    private final IngestOutboxRelay relay;
    private final IngestRelayProperties properties;

    public IngestOutboxRelayJob(IngestOutboxRelay relay, IngestRelayProperties properties) {
        this.relay = relay;
        this.properties = properties;
    }

    @Override
    public String execute(String ignored) {
        int count = properties.tenants().stream().mapToInt(relay::runOnce).sum();
        return "processed outbox attempts=" + count;
    }
}
