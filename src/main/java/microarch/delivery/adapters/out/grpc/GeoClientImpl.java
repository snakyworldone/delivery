package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.GeoClient;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class GeoClientImpl implements GeoClient {
    private final ManagedChannel channel;
    private final GeoGrpc.GeoBlockingStub stub;

    public GeoClientImpl(ApplicationProperties properties) {
        var geoService = properties.getGrpc().getGeoService();
        this.channel = ManagedChannelBuilder.forAddress(geoService.getHost(), geoService.getPort())
                .usePlaintext()
                .build();
        this.stub = GeoGrpc.newBlockingStub(channel);
    }

    @PreDestroy
    public void shutdown() {
        if (!channel.isShutdown()) {
            channel.shutdown();
        }
    }

    @Override
    public Location getLocation(String street) {
        var request = GeoProto.GetGeolocationRequest.newBuilder()
                .setStreet(street)
                .build();
        var response = stub.withDeadlineAfter(5, TimeUnit.SECONDS).getGeolocation(request);
        if (!response.hasLocation()) {
            throw new IllegalStateException("Geo не вернул координаты");
        }

        var location = response.getLocation();
        return Location.create(location.getX(), location.getY()).getValueOrThrow();
    }
}
