package com.example.exam.service;

import com.example.exam.model.ViolationType;
import jakarta.annotation.PostConstruct;
import nu.pattern.OpenCV;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class OpenCvMonitoringService {

    @Value("${proctoring.face-cascade-path}")
    private String faceCascadePath;

    @Value("${proctoring.eye-cascade-path}")
    private String eyeCascadePath;

    private CascadeClassifier faceCascade;
    private CascadeClassifier eyeCascade;
    private boolean openCvReady;

    @PostConstruct
    public void init() {
        try {
            OpenCV.loadLocally();
            System.out.println("OpenCV loaded successfully");
            faceCascade = loadCascade(faceCascadePath);
            eyeCascade = loadCascade(eyeCascadePath);
            openCvReady = faceCascade != null && eyeCascade != null;
            if (openCvReady) {
                System.out.println("OpenCV cascades loaded successfully: face=" + (faceCascade != null) + ", eye=" + (eyeCascade != null));
            } else {
                System.out.println("OpenCV cascades failed to load: face=" + (faceCascade != null) + ", eye=" + (eyeCascade != null));
                System.out.println("Face cascade path: " + faceCascadePath);
                System.out.println("Eye cascade path: " + eyeCascadePath);
            }
        } catch (Throwable ex) {
            openCvReady = false;
            System.err.println("Failed to load OpenCV: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    public FrameSignal analyze(String imageData, Mat previousGrayFrame) {
        FrameSignal signal = new FrameSignal();
        if (!openCvReady) {
            System.out.println("OpenCV not ready, skipping analysis");
            return signal;
        }
        if (imageData == null || imageData.isBlank()) {
            System.out.println("Empty image data, skipping analysis");
            return signal;
        }

        Mat frame = decodeImage(imageData);
        if (frame.empty()) {
            System.out.println("Failed to decode image");
            return signal;
        }
        
        System.out.println("Analyzing frame: " + frame.width() + "x" + frame.height());

        Mat gray = new Mat();
        Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);
        Imgproc.equalizeHist(gray, gray);

        MatOfRect faces = new MatOfRect();
        // More lenient detection parameters
        faceCascade.detectMultiScale(gray, faces, 1.05, 3, 0, new Size(30, 30), new Size());
        Rect[] faceRects = faces.toArray();
        signal.setFaceCount(faceRects.length);
        signal.setUpdatedGrayFrame(gray.clone());

        System.out.println("Detected " + faceRects.length + " faces");
        for (int i = 0; i < faceRects.length; i++) {
            System.out.println("Face " + i + ": " + faceRects[i].x + "," + faceRects[i].y + " " + faceRects[i].width + "x" + faceRects[i].height);
        }

        if (faceRects.length == 0) {
            signal.addViolation(ViolationType.FACE_NOT_VISIBLE);
            System.out.println("No faces detected - adding FACE_NOT_VISIBLE violation");
            return signal;
        }

        if (faceRects.length > 1) {
            signal.addViolation(ViolationType.MULTIPLE_FACES);
        }

        Rect primaryFace = largestFace(faceRects);
        if (primaryFace != null) {
            Mat faceRegion = gray.submat(primaryFace);
            MatOfRect eyes = new MatOfRect();
            // More lenient eye detection
            eyeCascade.detectMultiScale(faceRegion, eyes, 1.05, 2, 0, new Size(15, 15), new Size());
            Rect[] eyeRects = eyes.toArray();
            int eyeCount = eyeRects.length;
            System.out.println("Detected " + eyeCount + " eyes in primary face");
            signal.setEyesVisible(eyeCount > 0);
            if (eyeCount == 0) {
                signal.addViolation(ViolationType.EYES_NOT_VISIBLE);
                signal.setLookingAwayCandidate(true);
                System.out.println("No eyes detected - adding EYES_NOT_VISIBLE violation");
            }

            double frameCenterX = gray.width() / 2.0;
            double faceCenterX = primaryFace.x + (primaryFace.width / 2.0);
            double normalizedOffset = Math.abs(faceCenterX - frameCenterX) / frameCenterX;
            if (normalizedOffset > 0.35) {
                signal.setLookingAwayCandidate(true);
            }
        }

        if (previousGrayFrame != null && !previousGrayFrame.empty()) {
            Mat previousResized = new Mat();
            Mat currentResized = new Mat();
            Imgproc.resize(previousGrayFrame, previousResized, new Size(160, 120));
            Imgproc.resize(gray, currentResized, new Size(160, 120));
            Mat diff = new Mat();
            Core.absdiff(previousResized, currentResized, diff);
            Scalar meanDiff = Core.mean(diff);
            System.out.println("Movement detection - mean diff: " + meanDiff.val[0]);
            // Lower threshold for movement detection
            if (meanDiff.val[0] > 15.0) {
                signal.addViolation(ViolationType.SUSPICIOUS_MOVEMENT);
                System.out.println("SUSPICIOUS_MOVEMENT detected with diff: " + meanDiff.val[0]);
            }
        }

        System.out.println("Analysis complete - faces: " + signal.getFaceCount() +
                          ", eyes visible: " + signal.isEyesVisible() +
                          ", violations: " + signal.getDetectedViolations().size());
        return signal;
    }

    private CascadeClassifier loadCascade(String cascadePath) {
        try {
            Path path = Path.of(cascadePath);
            if (!Files.exists(path)) {
                return null;
            }
            CascadeClassifier classifier = new CascadeClassifier(path.toAbsolutePath().toString());
            if (classifier.empty()) {
                return null;
            }
            return classifier;
        } catch (Exception ex) {
            return null;
        }
    }

    private Mat decodeImage(String imageData) {
        String payload = imageData;
        int commaIndex = imageData.indexOf(',');
        if (commaIndex >= 0) {
            payload = imageData.substring(commaIndex + 1);
        }
        byte[] bytes = Base64.getDecoder().decode(payload);
        MatOfByte mob = new MatOfByte(bytes);
        return Imgcodecs.imdecode(mob, Imgcodecs.IMREAD_COLOR);
    }

    private Rect largestFace(Rect[] faces) {
        Rect largest = null;
        double largestArea = 0;
        for (Rect face : faces) {
            double area = face.area();
            if (area > largestArea) {
                largest = face;
                largestArea = area;
            }
        }
        return largest;
    }

    public static class FrameSignal {
        private final List<ViolationType> detectedViolations = new ArrayList<>();
        private int faceCount;
        private boolean eyesVisible;
        private boolean lookingAwayCandidate;
        private Mat updatedGrayFrame;

        public List<ViolationType> getDetectedViolations() {
            return detectedViolations;
        }

        public void addViolation(ViolationType violationType) {
            if (!detectedViolations.contains(violationType)) {
                detectedViolations.add(violationType);
            }
        }

        public int getFaceCount() {
            return faceCount;
        }

        public void setFaceCount(int faceCount) {
            this.faceCount = faceCount;
        }

        public boolean isEyesVisible() {
            return eyesVisible;
        }

        public void setEyesVisible(boolean eyesVisible) {
            this.eyesVisible = eyesVisible;
        }

        public boolean isLookingAwayCandidate() {
            return lookingAwayCandidate;
        }

        public void setLookingAwayCandidate(boolean lookingAwayCandidate) {
            this.lookingAwayCandidate = lookingAwayCandidate;
        }

        public Mat getUpdatedGrayFrame() {
            return updatedGrayFrame;
        }

        public void setUpdatedGrayFrame(Mat updatedGrayFrame) {
            this.updatedGrayFrame = updatedGrayFrame;
        }
    }
}
