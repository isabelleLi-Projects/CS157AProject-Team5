package com.studyfinder.servlet;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import javax.imageio.ImageIO;

import com.studyfinder.model.SessionUser;
import com.studyfinder.service.SpotSuggestionService;
import com.studyfinder.util.AuthSession;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

@WebServlet("/suggest-spot")
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 10 * 1024 * 1024)
public class SpotSuggestionServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String context = request.getContextPath();
        String back = context + "/study-spots.jsp?nav=Find+Spots&";

        SessionUser current = AuthSession.current(request);

        if (current == null || current.id() == null || current.isGuest()) {
            response.sendRedirect(context + "/login.jsp");
            return;
        }

        if (!SessionUser.ROLE_STUDENT.equals(current.role())) {
            response.sendRedirect(
                    back + "error=Only+students+can+suggest+study+spots");
            return;
        }

        String photoPath = null;
        boolean saved = false;

        try {
            Part photo = request.getPart("photo");
            photoPath = savePhoto(photo);

            String error = new SpotSuggestionService().suggest(
                    current.id(),
                    request.getParameter("spotName"),
                    request.getParameter("buildingId"),
                    request.getParameter("locationDetails"),
                    request.getParameter("accessType"),
                    request.getParameter("capacity"),
                    request.getParameter("coordinates"),
                    request.getParameter("description"),
                    request.getParameterValues("amenities"),
                    photoPath);

            if (error == null) {
                saved = true;

                response.sendRedirect(
                        back + "message=Thanks!+An+admin+will+review+your+spot."
                                + "+You+earn+15+points+if+it+is+approved.");
            } else {
                response.sendRedirect(
                        back + "error=" + URLEncoder.encode(
                                error, StandardCharsets.UTF_8));
            }

        } catch (IllegalStateException exception) {
            response.sendRedirect(
                    back + "error=Photo+must+be+5+MB+or+smaller");

        } catch (IllegalArgumentException exception) {
            response.sendRedirect(
                    back + "error=" + URLEncoder.encode(
                            exception.getMessage(), StandardCharsets.UTF_8));

        } catch (Exception exception) {
            log("Spot suggestion failed", exception);

            response.sendRedirect(
                    back + "error=Your+suggestion+could+not+be+saved");

        } finally {
            if (!saved && photoPath != null) {
                try {
                    String directory = getServletContext()
                            .getRealPath("/assets/study_spots");

                    if (directory != null) {
                        Files.deleteIfExists(
                                Paths.get(directory).resolve(photoPath));
                    }
                } catch (IOException exception) {
                    log("Could not remove unused photo", exception);
                }
            }
        }
    }

    private String savePhoto(Part photo) throws IOException {

        if (photo == null || photo.getSize() == 0) {
            return null;
        }

        String fileName = photo.getSubmittedFileName().toLowerCase();
        String extension;
        String format;

        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            extension = ".jpg";
            format = "jpg";
        } else if (fileName.endsWith(".png")) {
            extension = ".png";
            format = "png";
        } else {
            throw new IllegalArgumentException(
                    "Only JPG and PNG images are allowed.");
        }

        java.awt.image.BufferedImage image;

        try (InputStream inputStream = photo.getInputStream()) {
            image = ImageIO.read(inputStream);
        }

        if (image == null) {
            throw new IllegalArgumentException(
                    "Please upload a valid image.");
        }

        String savedFileName = UUID.randomUUID() + extension;

        String realDirectory = getServletContext()
                .getRealPath("/assets/study_spots");

        if (realDirectory == null) {
            throw new IOException(
                    "Could not locate the study_spots directory.");
        }

        Path uploadDirectory = Paths.get(realDirectory);
        Files.createDirectories(uploadDirectory);

        Path destination = uploadDirectory.resolve(savedFileName);

        try {
            if (!ImageIO.write(image, format, destination.toFile())) {
                throw new IOException("Could not save the image.");
            }
        } catch (IOException exception) {
            Files.deleteIfExists(destination);
            throw exception;
        }

        return savedFileName;
    }
}