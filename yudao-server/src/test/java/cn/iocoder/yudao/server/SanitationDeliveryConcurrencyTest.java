package cn.iocoder.yudao.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.util.*;
import java.util.concurrent.*;
import static cn.iocoder.yudao.server.SanitationDeliveryIntegrationTest.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="ENG002G18_HTTP_TEST",matches="enabled")
class SanitationDeliveryConcurrencyTest {
    @Test
    void twoIndependentSessionsCompeteForTheSameVehicleWindow() throws Exception {
        var left=login(13401,1301);
        var right=login(13401,1301);
        var facility=facility(left);
        var a=batch(facility,13304,fixedTime().minusHours(3));
        var b=batch(facility,13304,fixedTime().minusHours(3));
        var barrier=new CyclicBarrier(2);
        var executor=Executors.newFixedThreadPool(2);
        try {
            var first=executor.submit(()->{ barrier.await(5,TimeUnit.SECONDS); return left.post(DELIVERY+"/batch/create",a); });
            var second=executor.submit(()->{ barrier.await(5,TimeUnit.SECONDS); return right.post(DELIVERY+"/batch/create",b); });
            var outcomes=List.of(first.get(20,TimeUnit.SECONDS),second.get(20,TimeUnit.SECONDS));
            assertEquals(1,outcomes.stream().filter(node->node.path("code").asInt(-1)==0).count());
            int winner=outcomes.get(0).path("code").asInt(-1)==0?0:1;
            assertEquals(ok(outcomes.get(winner)),ok(right.post(DELIVERY+"/batch/create",winner==0?a:b)));
            ok(left.post(DELIVERY+"/batch/create",batch(facility,13304,fixedTime().minusHours(3).plusMinutes(20))));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10,TimeUnit.SECONDS));
        }
    }
}
