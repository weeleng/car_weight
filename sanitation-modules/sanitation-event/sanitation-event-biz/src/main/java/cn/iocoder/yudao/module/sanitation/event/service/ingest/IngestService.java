package cn.iocoder.yudao.module.sanitation.event.service.ingest;

import cn.iocoder.yudao.module.sanitation.ingress.core.IngressInput;

public interface IngestService {
    IngestResult persist(IngressInput input);
}
