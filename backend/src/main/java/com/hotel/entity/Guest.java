package com.hotel.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "guests")
public class Guest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "guest_id")
    private Long guestId;

    @NotBlank(message = "Guest code is required")
    @Size(max = 30, message = "Guest code must not exceed 30 characters")
    @Column(name = "guest_code", nullable = false, unique = true, length = 30)
    private String guestCode;

    @NotBlank(message = "Full name is required")
    @Size(max = 150, message = "Full name must not exceed 150 characters")
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @NotBlank(message = "Phone is required")
    @Size(min = 7, max = 30, message = "Phone must be between 7 and 30 characters")
    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Email(message = "Email must be a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    @Column(name = "email", length = 150)
    private String email;

    @Size(max = 300, message = "Address must not exceed 300 characters")
    @Column(name = "address", length = 300)
    private String address;

    @Size(max = 50, message = "Identity type must not exceed 50 characters")
    @Column(name = "identity_type", length = 50)
    private String identityType;

    @Size(max = 100, message = "Identity reference must not exceed 100 characters")
    @Column(name = "identity_reference", length = 100)
    private String identityReference;

    public Long getGuestId() {
        return guestId;
    }

    public void setGuestId(Long guestId) {
        this.guestId = guestId;
    }

    public String getGuestCode() {
        return guestCode;
    }

    public void setGuestCode(String guestCode) {
        this.guestCode = guestCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getIdentityType() {
        return identityType;
    }

    public void setIdentityType(String identityType) {
        this.identityType = identityType;
    }

    public String getIdentityReference() {
        return identityReference;
    }

    public void setIdentityReference(String identityReference) {
        this.identityReference = identityReference;
    }
}
