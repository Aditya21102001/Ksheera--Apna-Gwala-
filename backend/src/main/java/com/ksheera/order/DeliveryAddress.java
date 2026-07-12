package com.ksheera.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Snapshot of the delivery destination, including geo-coordinates for the map. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class DeliveryAddress {

    @Column(name = "addr_line1")
    private String line1;

    @Column(name = "addr_line2")
    private String line2;

    @Column(name = "addr_city")
    private String city;

    @Column(name = "addr_pincode")
    private String pincode;

    @Column(name = "addr_landmark")
    private String landmark;

    @Column(name = "addr_lat")
    private Double latitude;

    @Column(name = "addr_lng")
    private Double longitude;
}
