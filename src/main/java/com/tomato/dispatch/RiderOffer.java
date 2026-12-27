package com.tomato.dispatch;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "rider_offers")
@Getter
@Setter
@NoArgsConstructor
public class RiderOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private Long riderId;

    private String status = "PENDING";

    private LocalDateTime expiresAt;
}
