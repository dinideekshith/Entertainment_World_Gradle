package com.example.demo.service;

import com.example.demo.model.CategoryVendorProfile;
import com.example.demo.model.CategoryVendorServiceItem;
import com.example.demo.model.Venue;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Shared serialization and formatting utilities for vendor venue/service client updates and media lists.
 */
public final class VendorClientInfoHelper {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private VendorClientInfoHelper() {}

    public static String serializeCustomerInfo(Map<String, Object> info) {
        if (info == null || info.isEmpty()) return null;
        Map<String, String> clean = new LinkedHashMap<>();
        putClean(clean, "serviceOrVenueNameType", str(info.get("serviceOrVenueNameType")));
        putClean(clean, "availabilityAndHours", str(info.get("availabilityAndHours")));
        putClean(clean, "locationAndMapOrCoverage", str(info.get("locationAndMapOrCoverage")));
        putClean(clean, "spaceAndSetupFacilities", str(info.get("spaceAndSetupFacilities")));
        putClean(clean, "technicalPowerAv", str(info.get("technicalPowerAv")));
        putClean(clean, "cateringAndCrewSupport", str(info.get("cateringAndCrewSupport")));
        putClean(clean, "parkingAccessSecurity", str(info.get("parkingAccessSecurity")));
        putClean(clean, "bookingTermsAndUpdates", str(info.get("bookingTermsAndUpdates")));
        putClean(clean, "coordinatorContact", str(info.get("coordinatorContact")));
        String fmt = trimOrNull(str(info.get("shareFormat")));
        clean.put("shareFormat", fmt != null ? fmt : "WhatsApp Quote / Brief");

        boolean anyContent = List.of(
                "serviceOrVenueNameType", "availabilityAndHours", "locationAndMapOrCoverage",
                "spaceAndSetupFacilities", "technicalPowerAv", "cateringAndCrewSupport",
                "parkingAccessSecurity", "bookingTermsAndUpdates", "coordinatorContact"
        ).stream().anyMatch(k -> isNotBlank(clean.get(k)));

        if (!anyContent) return null;
        clean.put("updatedAt", LocalDateTime.now().withNano(0).toString());
        try {
            return JSON_MAPPER.writeValueAsString(clean);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not serialize vendor information.");
        }
    }

    public static Map<String, Object> extractVenueInfo(Venue v) {
        Map<String, String> stored = parseStringMap(v != null ? v.getCustomerUpdateInfoJson() : null);

        String defaultNameType = v == null ? ""
                : (isNotBlank(v.getVenueType()) ? v.getVenueName() + " (" + v.getVenueType() + ")" : v.getVenueName());
        String defaultHours = "Full-Day Shift · Weekday / Weekend Bookings Available";
        String defaultLoc = "";
        if (v != null) {
            String addr = isNotBlank(v.getAddress()) ? v.getAddress() : (isNotBlank(v.getCity()) ? v.getCity() : "");
            defaultLoc = isNotBlank(v.getMapLink()) ? (addr.isEmpty() ? v.getMapLink() : addr + " | " + v.getMapLink()) : addr;
        }
        String defaultSpace = v == null ? "" : buildVenueSpaceSummary(v);
        String defaultTech = v == null ? "" : buildVenueTechSummary(v);
        String defaultCatering = v == null ? "" : ((v.isCateringArea() ? "Catering area" : "") + (v.isDiningArea() ? (v.isCateringArea() ? ", Dining hall" : "Dining hall") : ""));
        String defaultParking = v == null ? "" : ((v.isParking() ? "On-site vehicle parking" : "") + (v.isSecurity() ? (v.isParking() ? ", Site security" : "Site security") : ""));
        String defaultTerms = v == null ? "" : ("Base rate: ₹" + (v.getPricePerDay() != null ? v.getPricePerDay() : "0") + "/day"
                + (isNotBlank(v.getOtherFacilities()) ? " · " + v.getOtherFacilities() : ""));
        String defaultContact = "";
        if (v != null) {
            String owner = isNotBlank(v.getOwnerName()) ? v.getOwnerName() : (v.getVendor() != null ? v.getVendor().getFullName() : "");
            String phone = isNotBlank(v.getContactNumber()) ? (isNotBlank(v.getContactCountryCode()) ? v.getContactCountryCode() + " " : "") + v.getContactNumber() : "";
            defaultContact = (owner + (phone.isEmpty() ? "" : " (" + phone + ")")).trim();
        }
        return assembleResult(stored, defaultNameType, defaultHours, defaultLoc, defaultSpace,
                defaultTech, defaultCatering, defaultParking, defaultTerms, defaultContact);
    }

    public static Map<String, Object> extractServiceInfo(CategoryVendorServiceItem s, CategoryVendorProfile cp) {
        Map<String, String> stored = parseStringMap(s != null ? s.getCustomerUpdateInfoJson() : null);

        String defaultNameType = s == null ? ""
                : s.getServiceName() + (isNotBlank(s.getVendorCategory()) ? " (" + s.getVendorCategory() + ")" : "");
        String defaultHours = cp != null && isNotBlank(cp.getWorkingHours()) ? cp.getWorkingHours() : "Flexible Shoot & Event Shifts";
        String defaultLoc = "";
        if (s != null && isNotBlank(s.getLocation())) {
            defaultLoc = s.getLocation();
        } else if (cp != null) {
            defaultLoc = isNotBlank(cp.getServiceAreas()) ? cp.getCity() + " (" + cp.getServiceAreas() + ")" : safeStr(cp.getCity());
        }
        String defaultSpace = s != null ? safeStr(s.getSubCategory()) : "";
        String defaultTech = s != null ? safeStr(s.getDescription()) : "";
        String defaultTerms = s != null && s.getPrice() != null
                ? "₹" + s.getPrice() + " / " + safeStr(s.getPricingUnit()) + (s.getQuantity() != null ? " · Units: " + s.getQuantity() : "")
                : "";
        String defaultContact = "";
        if (cp != null) {
            defaultContact = (safeStr(cp.getContactPerson()) + (isNotBlank(cp.getPhone()) ? " (" + cp.getPhone() + ")" : "")).trim();
        }
        return assembleResult(stored, defaultNameType, defaultHours, defaultLoc, defaultSpace,
                defaultTech, "", "", defaultTerms, defaultContact);
    }

    private static Map<String, Object> assembleResult(
            Map<String, String> stored, String dNameType, String dHours, String dLoc,
            String dSpace, String dTech, String dCatering, String dParking, String dTerms, String dContact
    ) {
        String serviceOrVenueNameType = firstNonBlank(stored.get("serviceOrVenueNameType"), dNameType);
        String availabilityAndHours = firstNonBlank(stored.get("availabilityAndHours"), dHours);
        String locationAndMapOrCoverage = firstNonBlank(stored.get("locationAndMapOrCoverage"), dLoc);
        String spaceAndSetupFacilities = firstNonBlank(stored.get("spaceAndSetupFacilities"), dSpace);
        String technicalPowerAv = firstNonBlank(stored.get("technicalPowerAv"), dTech);
        String cateringAndCrewSupport = firstNonBlank(stored.get("cateringAndCrewSupport"), dCatering);
        String parkingAccessSecurity = firstNonBlank(stored.get("parkingAccessSecurity"), dParking);
        String bookingTermsAndUpdates = firstNonBlank(stored.get("bookingTermsAndUpdates"), dTerms);
        String coordinatorContact = firstNonBlank(stored.get("coordinatorContact"), dContact);
        String shareFormat = firstNonBlank(stored.get("shareFormat"), "WhatsApp Quote / Brief");
        String updatedAt = firstNonBlank(stored.get("updatedAt"), "");

        boolean hasInfo = !stored.isEmpty() && List.of(
                "serviceOrVenueNameType", "availabilityAndHours", "locationAndMapOrCoverage",
                "spaceAndSetupFacilities", "technicalPowerAv", "cateringAndCrewSupport",
                "parkingAccessSecurity", "bookingTermsAndUpdates", "coordinatorContact"
        ).stream().anyMatch(k -> isNotBlank(stored.get(k)));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("serviceOrVenueNameType", serviceOrVenueNameType);
        out.put("availabilityAndHours", availabilityAndHours);
        out.put("locationAndMapOrCoverage", locationAndMapOrCoverage);
        out.put("spaceAndSetupFacilities", spaceAndSetupFacilities);
        out.put("technicalPowerAv", technicalPowerAv);
        out.put("cateringAndCrewSupport", cateringAndCrewSupport);
        out.put("parkingAccessSecurity", parkingAccessSecurity);
        out.put("bookingTermsAndUpdates", bookingTermsAndUpdates);
        out.put("coordinatorContact", coordinatorContact);
        out.put("shareFormat", shareFormat);
        out.put("updatedAt", updatedAt);
        out.put("hasInfo", hasInfo);
        out.put("formattedMessage", buildFormattedBrief(
                serviceOrVenueNameType, availabilityAndHours, locationAndMapOrCoverage,
                spaceAndSetupFacilities, technicalPowerAv, cateringAndCrewSupport,
                parkingAccessSecurity, bookingTermsAndUpdates, coordinatorContact, shareFormat
        ));
        return out;
    }

    private static String buildFormattedBrief(
            String nameType, String hours, String loc, String space, String tech,
            String catering, String parking, String terms, String contact, String format
    ) {
        String fmt = format == null ? "" : format.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        if (fmt.contains("email")) {
            sb.append("Subject: Venue / Service Facilities & Rate Details — ").append(nameType).append("\n\n");
            sb.append("Dear Casting / Production Team,\n\nPlease find our complete setup, technical facilities, and booking terms for ").append(nameType).append(":\n\n");
        } else if (fmt.contains("checklist")) {
            sb.append("PRODUCTION VENDOR CHECKLIST — ").append(nameType).append("\n\n");
        } else {
            sb.append("🎬 *Production / Venue Details — ").append(nameType).append("* 🎬\n\n");
        }
        if (isNotBlank(hours)) sb.append("⏰ Availability & Shift Hours: ").append(hours).append("\n");
        if (isNotBlank(loc)) sb.append("📍 Location / Coverage / Map: ").append(loc).append("\n");
        if (isNotBlank(space)) sb.append("🏢 Space & Setup Facilities: ").append(space).append("\n");
        if (isNotBlank(tech)) sb.append("⚡ Technical, Power & AV: ").append(tech).append("\n");
        if (isNotBlank(catering)) sb.append("☕ Crew Hospitality & Pantry: ").append(catering).append("\n");
        if (isNotBlank(parking)) sb.append("🚚 Parking, Access & Security: ").append(parking).append("\n");
        if (isNotBlank(terms)) sb.append("📋 Terms, Pricing & Updates: ").append(terms).append("\n");
        if (isNotBlank(contact)) sb.append("📞 Coordinator Contact: ").append(contact).append("\n");
        return sb.toString().trim();
    }

    private static String buildVenueSpaceSummary(Venue v) {
        List<String> parts = new ArrayList<>();
        if (v.isAirConditioning()) parts.add("AC Hall");
        if (v.getMaxCapacity() != null) parts.add("Up to " + v.getMaxCapacity() + " pax");
        if (v.isStage()) parts.add("Stage");
        if (v.isChangingRooms()) parts.add("Green / Changing Rooms");
        return String.join(", ", parts);
    }

    private static String buildVenueTechSummary(Venue v) {
        List<String> parts = new ArrayList<>();
        if (v.isWifi()) parts.add("Wi-Fi");
        if (v.isPowerBackup()) parts.add("Power Backup");
        if (v.isGenerator()) parts.add("Generator Support");
        return String.join(", ", parts);
    }

    public static List<String> parseMediaEntries(String json) {
        if (!isNotBlank(json)) return List.of();
        try {
            List<String> parsed = JSON_MAPPER.readValue(json, new TypeReference<List<String>>() {});
            if (parsed == null) return List.of();
            return parsed.stream().filter(VendorClientInfoHelper::isNotBlank).map(String::trim).distinct().toList();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public static String serializeMediaEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) return null;
        List<String> deduped = new ArrayList<>();
        for (String e : entries) {
            if (isNotBlank(e) && !deduped.contains(e.trim())) deduped.add(e.trim());
        }
        if (deduped.isEmpty()) return null;
        try {
            return JSON_MAPPER.writeValueAsString(deduped);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static List<String> toMediaUrls(String json, String mediaPrefix) {
        return parseMediaEntries(json).stream()
                .map(entry -> (entry.startsWith("/") || entry.startsWith("http")) ? entry : mediaPrefix + entry)
                .toList();
    }

    private static Map<String, String> parseStringMap(String json) {
        if (!isNotBlank(json)) return Map.of();
        try {
            Map<String, String> parsed = JSON_MAPPER.readValue(json, new TypeReference<Map<String, String>>() {});
            return parsed == null ? Map.of() : parsed;
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private static void putClean(Map<String, String> map, String key, String val) {
        String v = trimOrNull(val);
        map.put(key, v == null ? "" : v);
    }

    private static String firstNonBlank(String primary, String fallback) {
        return isNotBlank(primary) ? primary.trim() : safeStr(fallback);
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static String safeStr(String s) { return s == null ? "" : s.trim(); }
    private static String trimOrNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s.trim(); }
    private static boolean isNotBlank(String s) { return s != null && !s.trim().isEmpty(); }
}
