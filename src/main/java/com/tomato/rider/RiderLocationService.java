package com.tomato.rider;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RiderLocationService {

    private final RiderRepository riderRepository;

    public RiderLocationService(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Transactional
    public Rider updateLocation(Long riderId, UpdateLocationRequest request) {

        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() -> new IllegalArgumentException("Rider not found"));

        rider.setLatitude(request.latitude());
        rider.setLongitude(request.longitude());
        rider.setLastLocationAt(LocalDateTime.now());

        return riderRepository.save(rider);
    }
}
