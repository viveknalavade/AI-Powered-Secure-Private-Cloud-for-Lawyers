package com.securelawyercloud.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "clients")
public class Client extends AccountProfile {
    @Size(max = 500) @Column(length = 500)
    private String address;
    @Size(max = 100) @Column(length = 100)
    private String city;
    @Size(max = 100) @Column(length = 100)
    private String state;

    protected Client() { }
    public Client(User user) { super(user, Role.CLIENT); }

    public void updateAddress(String address, String city, String state) {
        this.address = address;
        this.city = city;
        this.state = state;
    }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
}
