package com.tomato.rider;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Rider {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Integer capacity = 2;
    private Integer activeOrders = 0;
    private Boolean available = true;
    private Double latitude;
    private Double longitude;
    private LocalDateTime lastLocationAt;

    @Transient
    public boolean isOnline() {
        return lastLocationAt != null
                && lastLocationAt.isAfter(LocalDateTime.now().minusSeconds(60));
    }
}
