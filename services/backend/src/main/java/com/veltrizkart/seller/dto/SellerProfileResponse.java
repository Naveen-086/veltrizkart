package com.veltrizkart.seller.dto;

public class SellerProfileResponse {
    private Long id;
    private Long userId;
    private String shopName;
    private String contactPerson;
    private String phone;
    private String businessEmail;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String description;
    private String payoutMethod;
    private String payoutDestinationMasked;

    public SellerProfileResponse() {
    }

    public SellerProfileResponse(Long id, Long userId, String shopName, String contactPerson, String phone,
            String businessEmail, String addressLine1, String addressLine2, String city, String state,
            String postalCode, String country, String description, String payoutMethod,
            String payoutDestinationMasked) {
        this.id = id;
        this.userId = userId;
        this.shopName = shopName;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.businessEmail = businessEmail;
        this.addressLine1 = addressLine1;
        this.addressLine2 = addressLine2;
        this.city = city;
        this.state = state;
        this.postalCode = postalCode;
        this.country = country;
        this.description = description;
        this.payoutMethod = payoutMethod;
        this.payoutDestinationMasked = payoutDestinationMasked;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getBusinessEmail() { return businessEmail; }
    public void setBusinessEmail(String businessEmail) { this.businessEmail = businessEmail; }

    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String addressLine1) { this.addressLine1 = addressLine1; }

    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String addressLine2) { this.addressLine2 = addressLine2; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPayoutMethod() { return payoutMethod; }
    public void setPayoutMethod(String payoutMethod) { this.payoutMethod = payoutMethod; }

    public String getPayoutDestinationMasked() { return payoutDestinationMasked; }
    public void setPayoutDestinationMasked(String payoutDestinationMasked) { this.payoutDestinationMasked = payoutDestinationMasked; }
}
