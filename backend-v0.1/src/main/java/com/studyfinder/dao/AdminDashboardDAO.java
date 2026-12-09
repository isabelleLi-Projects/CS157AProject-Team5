package com.studyfinder.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.studyfinder.database.DatabaseConnection;

/** Read/write database operations used only by the administrator dashboard. */
public class AdminDashboardDAO {
    private List<Map<String, Object>> rows(String sql) throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++)
                    row.put(rs.getMetaData().getColumnLabel(i), rs.getObject(i));
                result.add(row);
            }
        }
        return result;
    }

    public Map<String, Integer> getCounts() throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection con = DatabaseConnection.getConnection();
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery(
                        "SELECT (SELECT COUNT(*) FROM study_spots WHERE is_active = 1) active_spots, "
                                + "(SELECT COUNT(*) FROM reports) reports, "
                                + "(SELECT COUNT(*) FROM reviews WHERE is_visible = 0) reviews, "
                                + "(SELECT COUNT(*) FROM users) users, "
                                + "(SELECT COUNT(*) FROM redeems) redemptions")) {
            if (rs.next()) {
                counts.put("activeSpots", rs.getInt("active_spots"));
                counts.put("reports", rs.getInt("reports"));
                counts.put("reviews", rs.getInt("reviews"));
                counts.put("users", rs.getInt("users"));
                counts.put("redemptions", rs.getInt("redemptions"));
            }
        }
        return counts;
    }

    /**
     * SQL condition that is true when report r is hidden: its newest row in
     * moderates
     * has action 'hidden'. Reports have no is_active column, so moderates (an
     * admin's
     * action on a report) records hide/restore instead.
     */
    public static final String REPORT_HIDDEN = "EXISTS (SELECT 1 FROM moderates m WHERE m.report_id = r.report_id AND m.action = 'hidden' "
            + "AND m.moderation_id = (SELECT MAX(m2.moderation_id) FROM moderates m2 WHERE m2.report_id = r.report_id))";

    public List<Map<String, Object>> getReports() throws SQLException {
        return rows("SELECT r.report_id id, CONCAT('Report on ', s.spot_name) label, u.full_name secondary, "
                + "DATE_FORMAT(r.created_at, '%Y-%m-%d %H:%i') meta, "
                + "CASE WHEN " + REPORT_HIDDEN + " THEN 'Inactive' ELSE 'Active' END status, "
                + "CASE WHEN " + REPORT_HIDDEN + " THEN 0 ELSE 1 END active "
                + "FROM reports r JOIN study_spots s ON s.spot_id = r.spot_id JOIN users u ON u.user_id = r.user_id "
                + "ORDER BY r.created_at DESC LIMIT 100");
    }

    public List<Map<String, Object>> getReviews() throws SQLException {
        return rows("SELECT rv.review_id id, CONCAT('Review of ', s.spot_name) label, "
            + "u.full_name secondary, rv.review_text details, "
            + "DATE_FORMAT(rv.created_at, '%Y-%m-%d %H:%i') meta, "
            + "CASE WHEN rv.is_visible = 1 THEN 'Visible' ELSE 'Hidden' END status, "
            + "rv.is_visible active "
            + "FROM reviews rv "
            + "JOIN study_spots s ON s.spot_id = rv.spot_id "
            + "JOIN users u ON u.user_id = rv.user_id "
            + "ORDER BY rv.created_at DESC LIMIT 100");
        }

    public List<Map<String, Object>> getUsers() throws SQLException {
        // Students can be deactivated (active is 1/0); administrators have active =
        // NULL, so no button.
        return rows("SELECT u.user_id id, u.full_name label, u.email secondary, u.account_status meta, "
                + "CASE WHEN a.user_id IS NOT NULL THEN 'Admin' WHEN u.account_status = 'inactive' THEN 'Inactive' ELSE 'Student' END status, "
                + "CASE WHEN a.user_id IS NOT NULL THEN NULL WHEN u.account_status = 'inactive' THEN 0 ELSE 1 END active "
                + "FROM users u LEFT JOIN administrators a ON a.user_id = u.user_id "
                + "ORDER BY u.created_at DESC LIMIT 100");
    }

    /**
     * Every study spot, active or not, so an admin can turn spots off and back on.
     */
    public List<Map<String, Object>> getAllSpots() throws SQLException {
        return rows("SELECT s.spot_id id, s.spot_name label, COALESCE(b.acronym, 'Outdoor') secondary, "
                + "s.location_details meta, CASE WHEN s.is_active = 1 THEN 'Active' ELSE 'Inactive' END status, "
                + "s.is_active active "
                + "FROM study_spots s LEFT JOIN buildings b ON b.building_id = s.building_id "
                // Student suggestions show in the Suggested Spots tab until an admin approves
                // them.
                + "WHERE s.suggestion_status IS NULL OR s.suggestion_status = 'approved' "
                + "ORDER BY s.spot_name");
    }

    public List<Map<String, Object>> getActivityLogs() throws SQLException {
        return rows("SELECT l.log_id id, l.action_type label, u.full_name secondary, "
                + "DATE_FORMAT(l.created_at, '%Y-%m-%d %H:%i') meta, 'Logged' status "
                + "FROM activity_logs l JOIN users u ON u.user_id = l.user_id ORDER BY l.created_at DESC LIMIT 100");
    }

    public List<Map<String, Object>> getRecentRedemptions() throws SQLException {
        return rows("SELECT r.redemption_id id, rw.reward_name label, u.full_name secondary, "
                + "DATE_FORMAT(r.redeemed_at, '%Y-%m-%d %H:%i') meta, r.status status "
                + "FROM redeems r JOIN rewards rw ON rw.reward_id = r.reward_id JOIN users u ON u.user_id = r.user_id "
                + "ORDER BY r.redeemed_at DESC LIMIT 10");
    }

    public List<Map<String, Object>> getSpotClicks() throws SQLException {
        return rows("SELECT s.spot_name spot, COUNT(v.view_id) clicks FROM study_spots s "
                + "LEFT JOIN study_spot_views v ON v.spot_id = s.spot_id WHERE s.is_active = 1 "
                + "GROUP BY s.spot_id, s.spot_name ORDER BY clicks DESC LIMIT 10");
    }

    public void addReward(String name, String description, int points, int stock, String photoPath)
            throws SQLException {
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(
                        "INSERT INTO rewards (reward_name, description, points_required, stock_quantity, is_active, photo_path, face_value) VALUES (?, ?, ?, ?, 1, ?, ?)")) {
            stmt.setString(1, name);
            stmt.setString(2, description);
            stmt.setInt(3, points);
            stmt.setInt(4, stock);
            stmt.setString(5, photoPath);
            stmt.setBigDecimal(6, java.math.BigDecimal.valueOf(points).divide(java.math.BigDecimal.valueOf(50)));
            stmt.executeUpdate();
        }
    }

    public void addStudySpot(String name, Integer buildingId, String location, String accessType, int capacity,
            BigDecimal latitude, BigDecimal longitude, String photoPath) throws SQLException {
        addStudySpot(name, buildingId, location, accessType, capacity, latitude, longitude, photoPath, null, List.of(),
                null);
    }

    /**
     * Adds a study spot, its amenities (provides) and its building's hours
     * (building_hours)
     * in one transaction, so either everything is saved or nothing is.
     *
     * @param amenityNames names from the form's checkboxes; names not in amenities
     *                     are skipped
     * @param hours        day name -> {opening "HH:mm", closing "HH:mm"}, or null
     *                     value for a closed day.
     *                     Pass null to leave building_hours unchanged (for example
     *                     an outdoor spot).
     */
    public void addStudySpot(String name, Integer buildingId, String location, String accessType, int capacity,
            BigDecimal latitude, BigDecimal longitude, String photoPath, String description, List<String> amenityNames,
            Map<String, String[]> hours) throws SQLException {
        String insertSpot = "INSERT INTO study_spots "
                + "(building_id, spot_name, location_details, "
                + "access_type, capacity, is_active, created_at, "
                + "latitude, longitude, photo_path, description) "
                + "VALUES (?, ?, ?, ?, ?, 1, CURRENT_TIMESTAMP, ?, ?, ?, ?)";
        // Link the new spot to each checked amenity (looked up by name).
        String insertProvides = "INSERT INTO provides (spot_id, amenity_id) "
                + "SELECT ?, amenity_id FROM amenities WHERE amenity_name = ? AND is_active = 1";
        // Hours belong to the building: add the day, or update it if it already exists.
        String upsertHours = "INSERT INTO building_hours (building_id, day_of_week, opening_time, closing_time) "
                + "VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE opening_time = VALUES(opening_time), closing_time = VALUES(closing_time)";
        // A day marked Closed has no row.
        String deleteHours = "DELETE FROM building_hours WHERE building_id = ? AND day_of_week = ?";

        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement spotStmt = con.prepareStatement(insertSpot, Statement.RETURN_GENERATED_KEYS);
                PreparedStatement providesStmt = con.prepareStatement(insertProvides);
                PreparedStatement upsertStmt = con.prepareStatement(upsertHours);
                PreparedStatement deleteStmt = con.prepareStatement(deleteHours)) {

            con.setAutoCommit(false);

            try {
                // Stores NULL when the spot is outdoors
                spotStmt.setObject(1, buildingId, java.sql.Types.INTEGER);
                spotStmt.setString(2, name);
                spotStmt.setString(3, location);
                spotStmt.setString(4, accessType);
                spotStmt.setInt(5, capacity);
                spotStmt.setBigDecimal(6, latitude);
                spotStmt.setBigDecimal(7, longitude);
                spotStmt.setString(8, photoPath);
                spotStmt.setString(9, description);
                spotStmt.executeUpdate();

                int spotId;
                try (ResultSet keys = spotStmt.getGeneratedKeys()) {
                    if (!keys.next())
                        throw new SQLException("New study spot id was not returned");
                    spotId = keys.getInt(1);
                }

                for (String amenity : amenityNames) {
                    providesStmt.setInt(1, spotId);
                    providesStmt.setString(2, amenity);
                    providesStmt.executeUpdate();
                }

                if (buildingId != null && hours != null) {
                    for (Map.Entry<String, String[]> day : hours.entrySet()) {
                        if (day.getValue() == null) {
                            deleteStmt.setInt(1, buildingId);
                            deleteStmt.setString(2, day.getKey());
                            deleteStmt.executeUpdate();
                        } else {
                            upsertStmt.setInt(1, buildingId);
                            upsertStmt.setString(2, day.getKey());
                            upsertStmt.setString(3, day.getValue()[0]);
                            upsertStmt.setString(4, day.getValue()[1]);
                            upsertStmt.executeUpdate();
                        }
                    }
                }

                con.commit();

            } catch (SQLException exception) {
                con.rollback();
                throw exception;

            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /**
     * Turns a student, study spot, review, or report on or off, and records it in
     * activity_logs, in one transaction.
     *
     * @return false when no row with that id exists
     */
    public boolean setActive(int adminId, String type, int id, boolean active) throws SQLException {
        String change;
        switch (type) {
            // Only students (not administrators) can be deactivated. Login refuses
            // 'inactive' accounts.
            case "student" -> change = "UPDATE users SET account_status = ? WHERE user_id = ? "
                    + "AND user_id IN (SELECT user_id FROM students)";
            // Pending or rejected suggestions are handled by Approve/Reject, not here.
            case "spot" -> change = "UPDATE study_spots SET is_active = ? WHERE spot_id = ? "
                    + "AND (suggestion_status IS NULL OR suggestion_status = 'approved')";
            case "review" -> change = "UPDATE reviews SET is_visible = ? WHERE review_id = ?";
            // Student photos: hide or show (spot_photos.is_visible).
            case "photo" -> change = "UPDATE spot_photos SET is_visible = ? WHERE photo_id = ?";
            // Reports: add a moderates row; the newest one decides if the report is hidden.
            case "report" -> change = "INSERT INTO moderates (administrator_id, report_id, action, reason, created_at) "
                    + "SELECT ?, report_id, ?, ?, NOW() FROM reports WHERE report_id = ?";
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        }
        String log = "INSERT INTO activity_logs (user_id, action_type, target_type, target_id, details, created_at) "
                + "VALUES (?, ?, ?, ?, ?, NOW())";

        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement changeStmt = con.prepareStatement(change);
                PreparedStatement logStmt = con.prepareStatement(log)) {
            con.setAutoCommit(false);
            try {
                switch (type) {
                    case "student" -> {
                        changeStmt.setString(1, active ? "active" : "inactive");
                        changeStmt.setInt(2, id);
                    }
                    case "spot", "review", "photo" -> {
                        changeStmt.setInt(1, active ? 1 : 0);
                        changeStmt.setInt(2, id);
                    }
                    default -> {
                        changeStmt.setInt(1, adminId);
                        changeStmt.setString(2, active ? "restored" : "hidden");
                        changeStmt.setString(3, active ? "Report made active by an administrator."
                                : "Report made inactive by an administrator.");
                        changeStmt.setInt(4, id);
                    }
                }
                if (changeStmt.executeUpdate() == 0) {
                    con.rollback();
                    return false;
                }
                logStmt.setInt(1, adminId);
                logStmt.setString(2, (active ? "activate_" : "deactivate_") + type);
                logStmt.setString(3, type);
                logStmt.setInt(4, id);
                logStmt.setString(5, "Administrator made " + type + " " + id + (active ? " active." : " inactive."));
                logStmt.executeUpdate();
                con.commit();
                return true;
            } catch (SQLException exception) {
                con.rollback();
                throw exception;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public List<Map<String, Object>> getBuildings() throws SQLException {
        List<Map<String, Object>> buildings = new ArrayList<>();

        // photo_path: the building's own photo if it has one, else the newest photo of
        // an existing spot in the building, used to autofill the photo on the Add
        // Study Spot form.
        String sql = "SELECT b.building_id, b.acronym, b.latitude, b.longitude, " +
                "COALESCE(b.photo_path, (SELECT s.photo_path FROM study_spots s " +
                " WHERE s.building_id = b.building_id AND s.photo_path IS NOT NULL AND s.photo_path <> '' " +
                " ORDER BY s.created_at DESC, s.spot_id DESC LIMIT 1)) AS photo_path " +
                "FROM buildings b ORDER BY b.acronym";

        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> building = new HashMap<>();
                building.put("id", rs.getInt("building_id"));
                building.put("name", rs.getString("acronym"));
                /*
                 * double latitude = rs.getDouble("latitude");
                 * building.put("latitude", rs.wasNull() ? null : latitude);
                 * double longitude = rs.getDouble("longitude");
                 * building.put("longitude", rs.wasNull() ? null : longitude);
                 */
                building.put("latitude", rs.getBigDecimal("latitude"));
                building.put("longitude", rs.getBigDecimal("longitude"));

                building.put("photoPath", rs.getString("photo_path"));
                buildings.add(building);
            }
        }
        return buildings;
    }

    /**
     * Saved opening/closing times for every building, used to autofill the hours on
     * the
     * Add Study Spot form. Each row: buildingId, day ("Monday"...), opening/closing
     * as "HH:mm".
     */
    public List<Map<String, Object>> getAllBuildingHours() throws SQLException {
        return rows("SELECT building_id AS buildingId, day_of_week AS day, "
                + "TIME_FORMAT(opening_time, '%H:%i') AS opening, TIME_FORMAT(closing_time, '%H:%i') AS closing "
                + "FROM building_hours");
    }

    /**
     * Newest photo of an existing spot in the building, or null if none. The server
     * looks
     * this up itself instead of trusting a file name sent by the browser.
     */
    public String getBuildingPhoto(int buildingId) throws SQLException {
        String sql = "SELECT photo_path FROM study_spots "
                + "WHERE building_id = ? AND photo_path IS NOT NULL AND photo_path <> '' "
                + "ORDER BY created_at DESC, spot_id DESC LIMIT 1";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, buildingId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString("photo_path") : null;
            }
        }
    }

    /**
     * One study spot's editable fields, plus its checked amenity names, for the
     * admin
     * Edit form. Works on any spot in {@link #getAllSpots()} - admin-added or a
     * student's suggestion the admin already approved - there is nothing
     * student-suggested spots have that admin-added ones don't.
     *
     * @return null if no spot with that id exists
     */
    public Map<String, Object> getSpotForEdit(int spotId) throws SQLException {
        String sql = "SELECT spot_id, building_id, spot_name, location_details, access_type, "
                + "capacity, latitude, longitude, photo_path, description FROM study_spots WHERE spot_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, spotId);
            Map<String, Object> spot = null;
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    spot = new LinkedHashMap<>();
                    spot.put("id", rs.getInt("spot_id"));
                    spot.put("buildingId", (Integer) rs.getObject("building_id"));
                    spot.put("spotName", rs.getString("spot_name"));
                    spot.put("locationDetails", rs.getString("location_details"));
                    spot.put("accessType", rs.getString("access_type"));
                    spot.put("capacity", rs.getInt("capacity"));
                    spot.put("latitude", rs.getBigDecimal("latitude"));
                    spot.put("longitude", rs.getBigDecimal("longitude"));
                    spot.put("photoPath", rs.getString("photo_path"));
                    spot.put("description", rs.getString("description"));
                }
            }
            if (spot == null)
                return null;

            List<String> amenityNames = new ArrayList<>();
            String amenitySql = "SELECT a.amenity_name FROM provides p "
                    + "JOIN amenities a ON a.amenity_id = p.amenity_id WHERE p.spot_id = ?";
            try (PreparedStatement amenityStmt = con.prepareStatement(amenitySql)) {
                amenityStmt.setInt(1, spotId);
                try (ResultSet rs = amenityStmt.executeQuery()) {
                    while (rs.next())
                        amenityNames.add(rs.getString("amenity_name"));
                }
            }
            spot.put("amenities", amenityNames);
            return spot;
        }
    }

    /**
     * Updates every editable field of an existing study spot - name, building,
     * location, access type, capacity, coordinates, description, amenities, and (if
     * the building changed or stayed the same) its building's hours - in one
     * transaction. {@code photoPath} is the new upload's saved file name, or the
     * spot's current photo when the admin didn't choose a new file.
     */
    public void updateStudySpot(int spotId, String name, Integer buildingId, String location, String accessType,
            int capacity, BigDecimal latitude, BigDecimal longitude, String photoPath, String description,
            List<String> amenityNames, Map<String, String[]> hours) throws SQLException {
        String updateSpot = "UPDATE study_spots SET building_id = ?, spot_name = ?, location_details = ?, "
                + "access_type = ?, capacity = ?, latitude = ?, longitude = ?, photo_path = ?, description = ? "
                + "WHERE spot_id = ?";
        String deleteProvides = "DELETE FROM provides WHERE spot_id = ?";
        String insertProvides = "INSERT INTO provides (spot_id, amenity_id) "
                + "SELECT ?, amenity_id FROM amenities WHERE amenity_name = ? AND is_active = 1";
        String upsertHours = "INSERT INTO building_hours (building_id, day_of_week, opening_time, closing_time) "
                + "VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE opening_time = VALUES(opening_time), closing_time = VALUES(closing_time)";
        String deleteHours = "DELETE FROM building_hours WHERE building_id = ? AND day_of_week = ?";

        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement spotStmt = con.prepareStatement(updateSpot);
                PreparedStatement deleteProvidesStmt = con.prepareStatement(deleteProvides);
                PreparedStatement providesStmt = con.prepareStatement(insertProvides);
                PreparedStatement upsertStmt = con.prepareStatement(upsertHours);
                PreparedStatement deleteHoursStmt = con.prepareStatement(deleteHours)) {

            con.setAutoCommit(false);
            try {
                spotStmt.setObject(1, buildingId, java.sql.Types.INTEGER);
                spotStmt.setString(2, name);
                spotStmt.setString(3, location);
                spotStmt.setString(4, accessType);
                spotStmt.setInt(5, capacity);
                spotStmt.setBigDecimal(6, latitude);
                spotStmt.setBigDecimal(7, longitude);
                spotStmt.setString(8, photoPath);
                spotStmt.setString(9, description);
                spotStmt.setInt(10, spotId);
                if (spotStmt.executeUpdate() == 0) {
                    throw new SQLException("Study spot " + spotId + " no longer exists");
                }

                deleteProvidesStmt.setInt(1, spotId);
                deleteProvidesStmt.executeUpdate();
                for (String amenity : amenityNames) {
                    providesStmt.setInt(1, spotId);
                    providesStmt.setString(2, amenity);
                    providesStmt.executeUpdate();
                }

                if (buildingId != null && hours != null) {
                    for (Map.Entry<String, String[]> day : hours.entrySet()) {
                        if (day.getValue() == null) {
                            deleteHoursStmt.setInt(1, buildingId);
                            deleteHoursStmt.setString(2, day.getKey());
                            deleteHoursStmt.executeUpdate();
                        } else {
                            upsertStmt.setInt(1, buildingId);
                            upsertStmt.setString(2, day.getKey());
                            upsertStmt.setString(3, day.getValue()[0]);
                            upsertStmt.setString(4, day.getValue()[1]);
                            upsertStmt.executeUpdate();
                        }
                    }
                }

                con.commit();
            } catch (SQLException exception) {
                con.rollback();
                throw exception;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }
}
