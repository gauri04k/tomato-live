package com.tomato.evaluation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.user.*;
import com.tomato.rider.*;
import com.tomato.restaurant.*;
import com.tomato.security.JwtService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/eval")
public class EvaluationController {

    private final UserRepository userRepository;
    private final RiderRepository riderRepository;
    private final RestaurantRepository restaurantRepository;
    private final JwtService jwtService;

    @Value("${app.eval.enabled:false}")
    private boolean evaluationEnabled;

    public EvaluationController(
            UserRepository userRepository,
            RiderRepository riderRepository,
            RestaurantRepository restaurantRepository,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.restaurantRepository = restaurantRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/actors")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public EvaluationResponse createActors(
            @Valid @RequestBody EvaluationRequest request) {

        if (!evaluationEnabled) {
            throw new IllegalStateException("Evaluation API is disabled");
        }

        List<EvaluationResponse.Actor> riders = new ArrayList<>();
        List<EvaluationResponse.Actor> restaurants = new ArrayList<>();
        List<EvaluationResponse.Actor> customers = new ArrayList<>();

        for (int i = 0; i < request.riders(); i++) {
            User user = createUser(Role.RIDER);

            Rider rider = new Rider();
            rider.setUserId(user.getId());
            rider.setCapacity(request.rider_capacity());
            rider.setActiveOrders(0);
            rider.setAvailable(true);
            rider.setLatitude(request.near().lat());
            rider.setLongitude(request.near().lng());
            riderRepository.save(rider);

            riders.add(new EvaluationResponse.Actor(
                    rider.getId(),
                    jwtService.generateToken(user.getEmail(), Role.RIDER.name()),
                    rider.getCapacity()));
        }

        for (int i = 0; i < request.restaurants(); i++) {
            User user = createUser(Role.RESTAURANT);

            Restaurant restaurant = new Restaurant();
            restaurant.setUserId(user.getId());
            restaurant.setName("Test Restaurant " + (i + 1));
            restaurant.setLatitude(request.near().lat());
            restaurant.setLongitude(request.near().lng());
            restaurant.setActive(true);
            restaurantRepository.save(restaurant);

            restaurants.add(new EvaluationResponse.Actor(
                    restaurant.getId(),
                    jwtService.generateToken(user.getEmail(), Role.RESTAURANT.name()),
                    null));
        }

        for (int i = 0; i < request.customers(); i++) {
            User user = createUser(Role.CUSTOMER);

            customers.add(new EvaluationResponse.Actor(
                    user.getId(),
                    jwtService.generateToken(user.getEmail(), Role.CUSTOMER.name()),
                    null));
        }

        return new EvaluationResponse(riders, restaurants, customers);
    }

    private User createUser(Role role) {
        String unique = UUID.randomUUID().toString();

        User user = new User();
        user.setName("Test " + role);
        user.setEmail(unique + "@tomato-live.test");
        user.setPassword(UUID.randomUUID().toString());
        user.setRole(role);

        return userRepository.save(user);
    }
}