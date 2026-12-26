package com.engage.customer.document;

import com.engage.customer.enums.ProfileStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Document("customer_profiles")
@CompoundIndex(name = "tenant_customer", def = "{'tenantId': 1, 'customerId': 1}", unique = true)
@CompoundIndex(name = "tenant_status_updated", def = "{'tenantId': 1, 'status': 1, 'updatedAt': -1}")
public class CustomerProfileDocument {

    @Id
    private String id;
    private String tenantId;
    private String customerId;
    private String externalId;
    private String email;
    private String phone;
    private String firstName;
    private String lastName;
    private String gender;
    private LocalDate dateOfBirth;
    private String country;
    private String city;
    private String language;
    private String pushToken;
    private String webPushEndpoint;
    private String webPushP256dh;
    private String webPushAuth;
    private Map<String, Object> customAttributes = new LinkedHashMap<>();
    private Instant registrationDate;
    private Instant lastActiveAt;
    private ProfileStatus status;
    private String mergedIntoCustomerId;
    private Instant deletedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getPushToken() { return pushToken; }
    public void setPushToken(String pushToken) { this.pushToken = pushToken; }
    public String getWebPushEndpoint() { return webPushEndpoint; }
    public void setWebPushEndpoint(String webPushEndpoint) { this.webPushEndpoint = webPushEndpoint; }
    public String getWebPushP256dh() { return webPushP256dh; }
    public void setWebPushP256dh(String webPushP256dh) { this.webPushP256dh = webPushP256dh; }
    public String getWebPushAuth() { return webPushAuth; }
    public void setWebPushAuth(String webPushAuth) { this.webPushAuth = webPushAuth; }
    public Map<String, Object> getCustomAttributes() { return customAttributes; }
    public void setCustomAttributes(Map<String, Object> customAttributes) { this.customAttributes = customAttributes; }
    public Instant getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(Instant registrationDate) { this.registrationDate = registrationDate; }
    public Instant getLastActiveAt() { return lastActiveAt; }
    public void setLastActiveAt(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }
    public ProfileStatus getStatus() { return status; }
    public void setStatus(ProfileStatus status) { this.status = status; }
    public String getMergedIntoCustomerId() { return mergedIntoCustomerId; }
    public void setMergedIntoCustomerId(String mergedIntoCustomerId) { this.mergedIntoCustomerId = mergedIntoCustomerId; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
