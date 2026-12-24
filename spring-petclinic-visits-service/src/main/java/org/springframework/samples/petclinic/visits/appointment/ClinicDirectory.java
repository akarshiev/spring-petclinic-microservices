package org.springframework.samples.petclinic.visits.appointment;

import java.util.Arrays;

import org.springframework.cloud.client.loadbalancer.DeferringLoadBalancerInterceptor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
class ClinicDirectory {

    private final RestClient client;

    ClinicDirectory(RestClient.Builder builder, DeferringLoadBalancerInterceptor loadBalancer) {
        this.client = builder.requestInterceptor(loadBalancer).build();
    }

    void requireVet(int vetId) {
        Vet[] vets = get(Vet[].class, "http://vets-service/vets");
        if (Arrays.stream(vets).noneMatch(vet -> vet.id() == vetId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Veterinarian not found");
        }
    }

    private <T> T get(Class<T> type, String uri, Object... variables) {
        T result;
        try {
            result = client.get().uri(uri, variables).retrieve().body(type);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinic record not found", exception);
        } catch (RestClientException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic directory is unavailable", exception);
        }
        if (result == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic directory returned an empty response");
        }
        return result;
    }

    private record Vet(int id) {
    }
}
