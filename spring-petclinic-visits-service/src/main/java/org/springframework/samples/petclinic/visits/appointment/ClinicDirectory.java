package org.springframework.samples.petclinic.visits.appointment;

import java.util.Arrays;
import java.util.List;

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
        if (vets == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Veterinarian directory is unavailable");
        }
        if (Arrays.stream(vets).noneMatch(vet -> vet.id() == vetId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Veterinarian not found");
        }
    }

    void requireOwnedPet(int ownerId, int petId) {
        Owner owner = get(Owner.class, "http://customers-service/owners/{ownerId}", ownerId);
        if (owner == null || owner.pets() == null || owner.pets().stream().noneMatch(pet -> pet.id() == petId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found for this owner");
        }
    }

    private <T> T get(Class<T> type, String uri, Object... variables) {
        try {
            return client.get().uri(uri, variables).retrieve().body(type);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinic record not found", exception);
        } catch (RestClientException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic directory is unavailable", exception);
        }
    }

    private record Vet(int id) {
    }

    private record Owner(List<Pet> pets) {
    }

    private record Pet(int id) {
    }
}
