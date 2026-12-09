package com.studyfinder.servlet;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.math.BigDecimal;

import com.studyfinder.model.SessionUser;
import com.studyfinder.service.AdminDashboardService;
import com.studyfinder.util.AuthSession;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

@WebServlet("/admin-action")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 10 * 1024 * 1024)
public class AdminActionServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws ServletException, IOException {

        SessionUser current = AuthSession.current(request);

        if (current == null || !current.isAdmin()) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Administrator access required");
            return;
        }

        String action = request.getParameter("action");

        try {
            AdminDashboardService service = new AdminDashboardService();

            if ("addReward".equals(action)) {
                addReward(request, service);

            } else if ("addSpot".equals(action)) {
                addStudySpot(request, service);

            } else if ("editSpot".equals(action)) {
                // Admins can edit any study spot by id - admin-added, an approved
                // suggestion ("Existing study spots"), or one still pending review
                // ("Suggested Spots").
                editStudySpot(request, service);

            } else if ("reviewSuggestion".equals(action)) {
                // Approve (spot goes live, student +15 points) or reject (stays hidden) a
                // student's suggested spot.
                String decision = request.getParameter("decision");
                new com.studyfinder.service.SpotSuggestionService().review(current.id(), request.getParameter("id"),
                        decision);
                response.sendRedirect(
                        request.getContextPath() + "/study-spots.jsp?adminTab=Suggested+Spots&adminMessage="
                                + ("approve".equals(decision) ? "Spot+approved.+The+student+earned+15+points."
                                        : "Suggestion+rejected"));
                return;

            } else if ("setActive".equals(action)) {
                // Deactivate / reactivate a student, study spot, review, or report, then go
                // back to that tab.
                boolean active = "1".equals(request.getParameter("active"));
                service.setActive(current.id(), request.getParameter("type"), request.getParameter("id"),
                        request.getParameter("active"));
                String tab = request.getParameter("returnTab");
                response.sendRedirect(request.getContextPath() + "/study-spots.jsp?adminTab="
                        + java.net.URLEncoder.encode(tab == null ? "" : tab, java.nio.charset.StandardCharsets.UTF_8)
                        + "&adminMessage=" + (active ? "Made+active" : "Made+inactive"));
                return;

            } else {
                response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid administrator action");
                return;
            }

            response.sendRedirect(
                    request.getContextPath()
                            + "/study-spots.jsp?adminMessage=Saved");

        } catch (IllegalArgumentException exception) {
            // Bad form input (for example coordinates with too many decimals): go back with
            // a message.
            String message = exception instanceof NumberFormatException
                    ? "Please enter whole numbers where a number is required."
                    : exception.getMessage();
            String errorTab = request.getParameter("returnTab") == null ? "Add Study Spot"
                    : request.getParameter("returnTab");
            response.sendRedirect(request.getContextPath() + "/study-spots.jsp?adminTab="
                    + java.net.URLEncoder.encode(errorTab, java.nio.charset.StandardCharsets.UTF_8) + "&adminError="
                    + java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception exception) {
            log("Administrator action failed", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, exception.getMessage());
        }
    }

    private void addReward(HttpServletRequest request, AdminDashboardService service) throws Exception {
        Part rewardPhoto = request.getPart("rewardPhoto");
        String photoPath = savePhoto(rewardPhoto, "rewards");

        service.addReward(
                request.getParameter("rewardName"),
                request.getParameter("description"),
                Integer.parseInt(request.getParameter("pointsRequired")),
                Integer.parseInt(request.getParameter("stockQuantity")),
                photoPath);
    }

    private void addStudySpot(HttpServletRequest request, AdminDashboardService service) throws Exception {

        String buildingText = request.getParameter("buildingId");

        Integer buildingId = null;

        if (buildingText != null && !buildingText.isBlank()) {
            buildingId = Integer.parseInt(buildingText);
        }

        // Checks the format and that each value has at most 15 decimal places
        // (decimal(18,15)).
        BigDecimal[] coordinates = service.parseCoordinates(request.getParameter("coordinates"));
        BigDecimal latitude = coordinates[0];
        BigDecimal longitude = coordinates[1];

        Part photo = request.getPart("photo");

        String photoPath = savePhoto(photo, "study_spots");

        // No new upload: reuse the photo of another spot in the same building, if the
        // form asked for it.
        if (photoPath == null && "1".equals(request.getParameter("useBuildingPhoto"))) {
            photoPath = service.getBuildingPhoto(buildingId);
        }

        // Hours from the form: "MondayOpening" / "MondayClosing" etc. Closed days send
        // nothing.
        java.util.Map<String, String> openingTimes = new java.util.HashMap<>();
        java.util.Map<String, String> closingTimes = new java.util.HashMap<>();
        for (String day : new String[] { "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday",
                "Sunday" }) {
            openingTimes.put(day, request.getParameter(day + "Opening"));
            closingTimes.put(day, request.getParameter(day + "Closing"));
        }

        service.addStudySpot(
                request.getParameter("spotName"),
                buildingId,
                request.getParameter("locationDetails"),
                request.getParameter("accessType"),
                Integer.parseInt(request.getParameter("capacity")),
                latitude,
                longitude,
                photoPath,
                request.getParameter("description"),
                request.getParameterValues("amenities"),
                openingTimes,
                closingTimes);
    }

    // Same fields as addStudySpot, plus the spotId being edited. A new "photo"
    // upload
    // replaces the spot's photo; with no new upload, "currentPhotoPath" (hidden
    // field,
    // set by the edit form from what is already saved) is kept.
    private void editStudySpot(HttpServletRequest request, AdminDashboardService service) throws Exception {

        String buildingText = request.getParameter("buildingId");
        Integer buildingId = null;
        if (buildingText != null && !buildingText.isBlank()) {
            buildingId = Integer.parseInt(buildingText);
        }

        BigDecimal[] coordinates = service.parseCoordinates(request.getParameter("coordinates"));
        BigDecimal latitude = coordinates[0];
        BigDecimal longitude = coordinates[1];

        Part photo = request.getPart("photo");
        String photoPath = savePhoto(photo, "study_spots");
        if (photoPath == null) {
            photoPath = request.getParameter("currentPhotoPath");
        }

        java.util.Map<String, String> openingTimes = new java.util.HashMap<>();
        java.util.Map<String, String> closingTimes = new java.util.HashMap<>();
        for (String day : new String[] { "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday",
                "Sunday" }) {
            openingTimes.put(day, request.getParameter(day + "Opening"));
            closingTimes.put(day, request.getParameter(day + "Closing"));
        }

        service.updateStudySpot(
                request.getParameter("spotId"),
                request.getParameter("spotName"),
                buildingId,
                request.getParameter("locationDetails"),
                request.getParameter("accessType"),
                Integer.parseInt(request.getParameter("capacity")),
                latitude,
                longitude,
                photoPath,
                request.getParameter("description"),
                request.getParameterValues("amenities"),
                openingTimes,
                closingTimes);
    }

    // saving photo to tomcat/WEBAPP/SJSUStudyFinder/backend-v0.1/.../assets/rewards
    // before rebuilding the war file, you will need to copy this into your project
    // folder
    private String savePhoto(Part photo, String folder) throws IOException {

        if (photo == null || photo.getSize() == 0) {
            return null;
        }

        String originalFileName = Paths.get(photo.getSubmittedFileName()).getFileName().toString();

        String lowerFileName = originalFileName.toLowerCase();

        String extension;

        if (lowerFileName.endsWith(".jpg") || lowerFileName.endsWith(".jpeg")) {
            extension = ".jpg";
        } else if (lowerFileName.endsWith(".png")) {
            extension = ".png";
        } else if (lowerFileName.endsWith(".gif")) {
            extension = ".gif";
        } else {
            throw new IOException(
                    "Only JPG, PNG, and GIF images are allowed");
        }

        String savedFileName = UUID.randomUUID() + extension;

        // should be the acutal path of where your project is stored
        String realDirectory = getServletContext().getRealPath("/assets/" + folder);

        if (realDirectory == null) {
            throw new IOException(
                    "Could not locate the study_spots directory");
        }

        Path uploadDirectory = Paths.get(realDirectory);

        Files.createDirectories(uploadDirectory);

        Path destination = uploadDirectory.resolve(savedFileName);

        // test tomcat is saving to correct place
        System.out.println("Upload directory: " + uploadDirectory);
        System.out.println("Saving image to: " + destination);
        try (InputStream inputStream = photo.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        }

        return savedFileName;
    }
}