Place the OpenCV Haar cascade XML files in this folder before running live proctoring:

1. haarcascade_frontalface_alt.xml
2. haarcascade_eye_tree_eyeglasses.xml

The application reads them from these paths:

- ./opencv/haarcascade_frontalface_alt.xml
- ./opencv/haarcascade_eye_tree_eyeglasses.xml

If these files are missing, the proctoring UI will still work and browser violations will still be recorded,
but OpenCV face and eye detection will stay disabled.
