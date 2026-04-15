function createExamProctor(config) {
    const state = {
        mediaStream: null,
        frameIntervalId: null,
        warningCount: 0,
        hasSubmitted: false
    };

    const video = document.querySelector(config.webcamSelector);
    const canvas = document.querySelector(config.canvasSelector);
    const context = canvas ? canvas.getContext("2d") : null;

    const warningCountEl = document.querySelector(config.warningCountSelector);
    const warningLogEl = document.querySelector(config.warningLogSelector);
    const warningPopupEl = document.querySelector(config.warningPopupSelector);
    const webcamStateEl = document.querySelector(config.webcamStateSelector);
    const webcamStatusEl = document.querySelector(config.webcamStatusSelector);
    const enableCameraButton = document.querySelector(config.enableCameraButtonSelector);
    const autoSubmittedInput = document.querySelector(config.autoSubmittedSelector);
    const submittedReasonInput = document.querySelector(config.submittedReasonSelector);
    const examForm = document.querySelector(config.formSelector);

    if (!video || !canvas) {
        console.error("Video or Canvas element not found");
        return;
    }

    // Debug logging
    function debugLog(message, data = null) {
        const timestamp = new Date().toISOString().substring(11, 23);
        console.log(`[Proctor ${timestamp}] ${message}`, data || '');
        // Optionally update a debug element if present
        const debugEl = document.getElementById('cameraDebug');
        if (debugEl) {
            debugEl.innerHTML += `<div>${timestamp} ${message}</div>`;
        }
    }

    async function start() {
        if (state.mediaStream) {
            debugLog("Camera already started");
            return;
        }

        try {
            setWebcamStatus("Starting", "Requesting webcam access...");
            debugLog("Requesting camera permissions");

            // Check browser support
            if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
                throw new Error("Browser does not support getUserMedia");
            }

            // Request camera with constraints
            const constraints = {
                video: {
                    width: { ideal: 640 },
                    height: { ideal: 480 },
                    facingMode: "user"
                },
                audio: false
            };
            
            debugLog("Calling getUserMedia with constraints", constraints);
            state.mediaStream = await navigator.mediaDevices.getUserMedia(constraints);
            debugLog("Camera stream obtained", {
                active: state.mediaStream.active,
                videoTracks: state.mediaStream.getVideoTracks().length,
                audioTracks: state.mediaStream.getAudioTracks().length
            });

            // Ensure video element has required attributes
            video.autoplay = true;
            video.playsInline = true;
            video.muted = true;
            video.setAttribute('playsinline', '');
            video.setAttribute('webkit-playsinline', '');

            // Attach stream
            video.srcObject = state.mediaStream;
            debugLog("Stream attached to video element", {
                videoWidth: video.videoWidth,
                videoHeight: video.videoHeight,
                readyState: video.readyState,
                paused: video.paused
            });

            // Wait for video metadata to load
            await new Promise((resolve) => {
                if (video.readyState >= 2) { // HAVE_CURRENT_DATA or greater
                    resolve();
                } else {
                    video.addEventListener('loadedmetadata', resolve, { once: true });
                }
            });

            // IMPORTANT: Play the video
            debugLog("Attempting to play video...");
            try {
                await video.play();
                debugLog("Video.play() succeeded");
            } catch (playError) {
                debugLog("Video.play() failed, attempting muted play", playError);
                // If play fails due to autoplay policy, try with muted
                video.muted = true;
                try {
                    await video.play();
                    debugLog("Video.play() succeeded after muting");
                } catch (secondError) {
                    debugLog("Video.play() failed even with muted", secondError);
                    // Show user instruction
                    setWebcamStatus(
                        "Click to Start",
                        "Please click the 'Enable Camera' button to start video."
                    );
                    if (enableCameraButton) {
                        enableCameraButton.classList.remove("d-none");
                    }
                    // Stop the stream since we can't play
                    state.mediaStream.getTracks().forEach(track => track.stop());
                    state.mediaStream = null;
                    throw secondError;
                }
            }

            setWebcamStatus("Live", "Webcam is active.");
            debugLog("Camera started successfully", {
                videoWidth: video.videoWidth,
                videoHeight: video.videoHeight
            });

            if (enableCameraButton) {
                enableCameraButton.classList.add("d-none");
            }

            beginFrameMonitoring();

        } catch (error) {
            console.error("Camera start failed:", error);
            debugLog("Camera start failed", {
                name: error.name,
                message: error.message,
                constraint: error.constraint
            });

            let statusMessage = "Please allow camera access.";
            if (error.name === 'NotAllowedError' || error.name === 'PermissionDeniedError') {
                statusMessage = "Camera permission denied. Please allow camera access in browser settings.";
            } else if (error.name === 'NotFoundError' || error.name === 'DevicesNotFoundError') {
                statusMessage = "No camera found. Please connect a camera.";
            } else if (error.name === 'NotReadableError' || error.name === 'TrackStartError') {
                statusMessage = "Camera is in use by another application.";
            } else if (error.name === 'OverconstrainedError') {
                statusMessage = "Camera constraints cannot be satisfied.";
            } else if (error.name === 'AbortError') {
                statusMessage = "Camera access aborted.";
            } else {
                statusMessage = `Camera error: ${error.message}`;
            }

            setWebcamStatus(
                "Permission Needed",
                statusMessage
            );

            if (enableCameraButton) {
                enableCameraButton.classList.remove("d-none");
            }
        }
    }

    function stop() {
        stopFrameMonitoring();

        if (state.mediaStream) {
            state.mediaStream.getTracks().forEach(track => track.stop());
            state.mediaStream = null;
        }

        setWebcamStatus("Stopped", "Webcam monitoring stopped.");
    }

    function beginFrameMonitoring() {
        stopFrameMonitoring();

        state.frameIntervalId = setInterval(async () => {
            if (state.hasSubmitted || !state.mediaStream) return;

            const imageData = captureFrame();
            if (!imageData) return;

            const response = await postJson(config.frameApiUrl, {
                imageData
            });

            handleResponse(response);
        }, 4000);
    }

    function stopFrameMonitoring() {
        if (state.frameIntervalId) {
            clearInterval(state.frameIntervalId);
            state.frameIntervalId = null;
        }
    }

    function captureFrame() {
        if (!video.videoWidth || !video.videoHeight) {
            return null;
        }

        canvas.width = video.videoWidth;
        canvas.height = video.videoHeight;

        context.drawImage(video, 0, 0, canvas.width, canvas.height);

        return canvas.toDataURL("image/jpeg", 0.8);
    }

    async function reportBrowserViolation(type, details) {
        if (state.hasSubmitted) return;

        // Immediate client-side warning
        logWarning(`${type.replace(/_/g, ' ')} detected`);
        showPopup(`Warning: ${type.replace(/_/g, ' ')}`);

        const imageData = captureFrame();

        const response = await postJson(config.browserApiUrl, {
            violationType: type,
            details: details,
            imageData: imageData
        });

        handleResponse(response);
    }

    function bindBrowserMonitoring() {
        document.addEventListener("visibilitychange", function () {
            if (document.hidden) {
                reportBrowserViolation(
                    "TAB_SWITCH",
                    "Student changed tab"
                );
            }
        });

        window.addEventListener("blur", function () {
            reportBrowserViolation(
                "WINDOW_BLUR",
                "Browser lost focus"
            );
        });

        document.addEventListener("keydown", function (e) {
            if (e.key === "F12") {
                reportBrowserViolation(
                    "DEVTOOLS",
                    "Developer tools opened"
                );
            }

            if (e.ctrlKey && e.shiftKey && e.key === "I") {
                reportBrowserViolation(
                    "DEVTOOLS",
                    "Developer tools shortcut"
                );
            }
        });

        if (examForm) {
            examForm.addEventListener("submit", function () {
                state.hasSubmitted = true;
                stop();
            });
        }
    }

    function handleResponse(response) {
        if (!response) return;

        if (typeof response.warningCount === "number") {
            state.warningCount = response.warningCount;

            if (warningCountEl) {
                warningCountEl.textContent = response.warningCount;
            }
        }

        if (response.violations?.length > 0) {
            response.violations.forEach(v => {
                logWarning(v.replaceAll("_", " "));
            });

            showPopup("Warning: " + response.violations.join(", "));
        }

        if (response.autoSubmit && !state.hasSubmitted) {
            state.hasSubmitted = true;

            if (autoSubmittedInput) {
                autoSubmittedInput.value = "true";
            }

            if (submittedReasonInput) {
                submittedReasonInput.value =
                    response.submittedReason ||
                    "Auto-submitted due to violations";
            }

            showPopup("Exam auto-submitted");

            setTimeout(() => {
                examForm.submit();
            }, 1500);
        }
    }

    function logWarning(message) {
        if (!warningLogEl) return;

        const entry = document.createElement("li");
        entry.textContent =
            new Date().toLocaleTimeString() + " - " + message;

        warningLogEl.prepend(entry);
    }

    function showPopup(message) {
        if (!warningPopupEl) return;

        warningPopupEl.textContent = message;
        warningPopupEl.style.display = "block";

        clearTimeout(warningPopupEl._timeoutId);

        warningPopupEl._timeoutId = setTimeout(() => {
            warningPopupEl.style.display = "none";
        }, 3000);
    }

    function setWebcamStatus(label, text) {
        if (webcamStateEl) {
            webcamStateEl.innerHTML = label;
        }

        if (webcamStatusEl) {
            webcamStatusEl.textContent = text;
        }
    }

    async function postJson(url, payload) {
        try {
            const response = await fetch(url, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(payload),
                credentials: "include"
            });

            if (!response.ok) {
                console.error("HTTP Error:", response.status);
                return null;
            }

            return await response.json();

        } catch (error) {
            console.error("Network error:", error);
            return null;
        }
    }

    if (enableCameraButton) {
        enableCameraButton.addEventListener("click", start);
    }

    // Better auto start with page load and visibility handling
    function attemptAutoStart() {
        // Check if browser supports getUserMedia
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
            setWebcamStatus(
                "Unsupported",
                "Browser does not support webcam"
            );
            return;
        }

        // Check if page is visible (not in background tab)
        if (document.visibilityState === 'hidden') {
            debugLog("Page is hidden, delaying auto-start");
            // Wait for page to become visible
            const onVisibilityChange = () => {
                if (document.visibilityState === 'visible') {
                    document.removeEventListener('visibilitychange', onVisibilityChange);
                    setTimeout(start, 300);
                }
            };
            document.addEventListener('visibilitychange', onVisibilityChange);
            return;
        }

        // Small delay to ensure DOM is fully ready
        setTimeout(start, 500);
    }

    // Start when DOM is ready and page is loaded
    if (document.readyState === 'loading') {
        // Wait for DOMContentLoaded or load
        window.addEventListener('DOMContentLoaded', () => {
            debugLog("DOMContentLoaded - attempting auto-start");
            attemptAutoStart();
        });
    } else {
        // DOM already loaded, wait for load event for resources
        if (document.readyState === 'interactive' || document.readyState === 'complete') {
            debugLog("Document already interactive, waiting for load event");
            window.addEventListener('load', () => {
                debugLog("Window load - attempting auto-start");
                attemptAutoStart();
            });
        }
    }

    // Fallback: if load event already fired, start now
    if (document.readyState === 'complete') {
        setTimeout(() => {
            debugLog("Document already complete, auto-start now");
            attemptAutoStart();
        }, 1000);
    }

    bindBrowserMonitoring();

    return {
        start,
        stop,
        captureFrame
    };
}