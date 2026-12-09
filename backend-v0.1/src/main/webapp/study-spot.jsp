<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.sql.SQLException" %>
<%@ page import="java.util.List" %>
<%@ page import="com.studyfinder.model.SessionUser" %>
<%@ page import="com.studyfinder.model.SpotDetail" %>
<%@ page import="com.studyfinder.service.SpotService" %>
<%@ page import="com.studyfinder.util.AuthSession" %>
<%@ page import="com.studyfinder.dao.StudyFinderDAO" %>
<%!
    private String js(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n")
                .replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
                .replace("<", "\\u003c");
    }
    private String jsOrNull(String value) {
        return value == null ? "null" : "\"" + js(value) + "\"";
    }
%>
<%
    SessionUser currentUser = AuthSession.current(request);
    if (currentUser == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }
    int spotId;
    try {
        spotId = Integer.parseInt(request.getParameter("id"));
    } catch (NumberFormatException exception) {
        response.sendRedirect(request.getContextPath() + "/study-spots.jsp?error=Spot+not+found");
        return;
    }
    boolean isStudent = SessionUser.ROLE_STUDENT.equals(currentUser.role()) && currentUser.id() != null;
    SpotDetail spot;
    try {
        spot = new SpotService().getSpotDetail(spotId, isStudent ? currentUser.id() : null);
    } catch (SQLException exception) {
        log("Unable to load study spot " + spotId, exception);
        response.sendRedirect(request.getContextPath() + "/study-spots.jsp?error=The+spot+could+not+be+loaded");
        return;
    }
    if (spot == null) {
        response.sendRedirect(request.getContextPath() + "/study-spots.jsp?error=Spot+not+found");
        return;
    }
    if (currentUser.isGuest() && !spot.isPublicAccess()) {
        response.sendRedirect(request.getContextPath() + "/study-spots.jsp?error=Log+in+to+view+this+spot");
        return;
    }
    new StudyFinderDAO().recordStudySpotView(spotId, currentUser.id());
    String imageUrl = "";
    if (spot.getPhotoPath() != null && !spot.getPhotoPath().isBlank()) {
        imageUrl = request.getContextPath() + "/assets/study_spots/" + spot.getPhotoPath();
    }
    SpotDetail.Report latest = spot.getLatestReport();
    // Combined rating and typical conditions by time of day.
    com.studyfinder.service.SpotRatingService ratingService = new com.studyfinder.service.SpotRatingService();
    com.studyfinder.service.SpotRatingService.Rating overall = null;
    List<com.studyfinder.service.SpotRatingService.TimeOfDay> timeOfDay = List.of();
    try {
        overall = ratingService.getRating(spotId);
        timeOfDay = ratingService.getTimeOfDay(spotId);
    } catch (SQLException exception) {
        log("Unable to load rating for spot " + spotId, exception);
    }
    // Student photos (needs sql/migrations/add_spot_photos.sql).
    List<java.util.Map<String, Object>> photos = List.of();
    try {
        photos = new com.studyfinder.service.SpotPhotoService().getVisiblePhotos(spotId);
    } catch (SQLException exception) {
        log("Unable to load photos for spot " + spotId, exception);
    }
    List<SpotDetail.Report> reports = spot.getRecentReports();
%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><%= spot.getName().replace("<", "&lt;") %> | StudyFinder</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/index-D1UIYfHb.css">
</head>
<body>
<div id="root"></div>
<script>
window.studyFinderContext = "<%= js(request.getContextPath()) %>";
window.currentUser = { id: <%= currentUser.id() == null ? "null" : currentUser.id() %>, name: "<%= js(currentUser.name()) %>", email: "<%= js(currentUser.email()) %>", role: "<%= js(currentUser.role()) %>" };
window.flashMessage = "<%= js(request.getParameter("message")) %>";
window.flashError = "<%= js(request.getParameter("error")) %>";
window.spotDetail = {
  spotId: <%= spot.getSpotId() %>,
  name: "<%= js(spot.getName()) %>",
  rating:<%= spot.getAverageRating() %>,
  reviewCount:<%= spot.getReviewCount() %>,
  buildingName: "<%= js(spot.getBuildingName()) %>",
  buildingAcronym: "<%= js(spot.getBuildingAcronym()) %>",
  locationDetails: "<%= js(spot.getLocationDetails()) %>",
  description: "<%= js(spot.getDescription()) %>",
  capacity: <%= spot.getCapacity() %>,
  accessType: "<%= js(spot.getAccessType()) %>",
  img: "<%= js(imageUrl) %>",
  latitude: "<%= spot.getLatitude() == null ? "" : spot.getLatitude().toPlainString() %>",
  longitude: "<%= spot.getLongitude() == null ? "" : spot.getLongitude().toPlainString() %>",
  hours: { today: "<%= js(spot.getToday()) %>", opening: <%= jsOrNull(spot.getOpeningTime()) %>, closing: <%= jsOrNull(spot.getClosingTime()) %>, openNow: <%= spot.getOpenNow() == null ? "null" : spot.getOpenNow() %> },
  amenities: [<% for (int i = 0; i < spot.getAmenities().size(); i++) { SpotDetail.Amenity a = spot.getAmenities().get(i); %>
    { name: "<%= js(a.name()) %>", description: "<%= js(a.description()) %>", notes: "<%= js(a.notes()) %>" }<%= i + 1 < spot.getAmenities().size() ? "," : "" %><% } %>
  ],
  reports: [<% for (int i = 0; i < reports.size(); i++) { SpotDetail.Report r = reports.get(i); %>
    { reportId: <%= r.reportId() %>, authorName: "<%= js(r.authorFirstName()) %>", noise: "<%= js(r.noise()) %>", crowdedness: "<%= js(r.crowdedness()) %>", outlets: <%= r.outlets() == null ? "null" : r.outlets() %>, smell: "<%= js(r.smell()) %>", wifi: "<%= js(r.wifi()) %>", notes: "<%= js(r.notes()) %>", createdAt: "<%= js(r.createdAt()) %>", minutesAgo: <%= r.minutesAgo() %>, confirmed: <%= r.confirmed() %>, disputed: <%= r.disputed() %> }<%= i + 1 < reports.size() ? "," : "" %><% } %>
  ],
  reviews: [
    <% for (int i = 0; i < spot.getReviews().size(); i++) { SpotDetail.Review rv = spot.getReviews().get(i); %>
    { reviewId: <%= rv.reviewId() %>, mine: <%= currentUser.id() != null && rv.userId() == currentUser.id() %>, firstName: "<%= js(rv.firstName()) %>", rating: <%= rv.rating() %>, text: "<%= js(rv.text()) %>", createdAt: "<%= js(rv.createdAt()) %>" }<%= i + 1 < spot.getReviews().size() ? "," : "" %>
    <% } %>
  ],
  currentUserRating: <%= jsOrNull(spot.getCurrentUserRating()) %>,
  overall: <% if (overall == null) { %>null<% } else { %>{ score: <%= overall.overall() == null ? "null" : overall.overall() %>, avgStars: <%= overall.avgStars() %>, reviewCount: <%= overall.reviewCount() %>, accuracyPercent: <%= overall.accuracyPercent() == null ? "null" : overall.accuracyPercent() %>, ratingCount: <%= overall.ratingCount() %> }<% } %>,
  photos: [<% for (int i = 0; i < photos.size(); i++) { java.util.Map<String, Object> p = photos.get(i); %>{ url: "<%= js(request.getContextPath() + "/assets/spot_photos/" + p.get("photoPath")) %>", firstName: "<%= js(String.valueOf(p.get("firstName"))) %>", uploadedAt: "<%= js(String.valueOf(p.get("uploadedAt"))) %>" }<%= i + 1 < photos.size() ? "," : "" %><% } %>],
  timeOfDay: [<% for (int i = 0; i < timeOfDay.size(); i++) { com.studyfinder.service.SpotRatingService.TimeOfDay block = timeOfDay.get(i); %>{ block: "<%= js(block.block()) %>", reports: <%= block.reports() %>, noise: "<%= js(block.noise()) %>", crowdedness: "<%= js(block.crowdedness()) %>" }<%= i + 1 < timeOfDay.size() ? "," : "" %><% } %>],
  isOwnLatestReport: <%= latest != null && currentUser.id() != null && latest.authorId() == currentUser.id() %>
};
</script>
<script>
document.addEventListener('submit', function (event) {
    const form = event.target;
    if (!(form instanceof HTMLFormElement)|| (!form.action.includes("report-spot.jsp") && !form.action.includes("rate-spot.jsp"))) {
        return;
    }
    event.preventDefault();
    // form.submit() below does not send the clicked button's name/value, so the
    // Accurate/Inaccurate choice (name="result") would be lost. Copy it into a hidden input.
    form.querySelector('input[data-submitter]')?.remove();
    const submitter = event.submitter;
    if (submitter && submitter.name) {
        const choice = document.createElement('input');
        choice.type = 'hidden'; choice.name = submitter.name; choice.value = submitter.value;
        choice.setAttribute('data-submitter', '');
        form.append(choice);
    }
    if (!navigator.geolocation) {
        alert('Location is not supported by your browser.');
        return;
    }
    navigator.geolocation.getCurrentPosition(function (position) {
        form.querySelector('input[name="latitude"]')?.remove();
        form.querySelector('input[name="longitude"]')?.remove();
        const latitude = document.createElement('input');
        latitude.type = 'hidden'; latitude.name = 'latitude'; latitude.value = position.coords.latitude;
        const longitude = document.createElement('input');
        longitude.type = 'hidden'; longitude.name = 'longitude'; longitude.value = position.coords.longitude;
        form.append(latitude, longitude);
        form.submit();
    }, function () {
        alert('Please turn on location permission to earn points.');
    });
});
</script>
<script type="module" src="${pageContext.request.contextPath}/assets/index-DVD6oRLw.js "></script>
</body>
</html>
