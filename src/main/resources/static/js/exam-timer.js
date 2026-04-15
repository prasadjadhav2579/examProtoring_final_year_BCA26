/**
 * Starts a countdown timer.
 * @param {number} durationInMinutes - The total duration of the exam in minutes.
 * @param {HTMLElement} displayElement - The HTML element (e.g., a <div>) to display the timer.
 * @param {HTMLFormElement} formElement - The HTML form element to auto-submit when time is up.
 */
function startTimer(durationInMinutes, displayElement, formElement) {
    console.log('startTimer called with duration:', durationInMinutes, 'display:', displayElement, 'form:', formElement);
    
    if (!displayElement) {
        console.error('Timer display element not found!');
        return;
    }
    
    if (!formElement) {
        console.warn('Form element not provided, auto-submit will not work');
    }
    
    let timer = durationInMinutes * 60;
    let minutes, seconds;
    
    console.log('Starting timer with', timer, 'seconds');

    const interval = setInterval(function () {
        minutes = parseInt(timer / 60, 10);
        seconds = parseInt(timer % 60, 10);

        // Add leading zeros if needed
        minutes = minutes < 10 ? "0" + minutes : minutes;
        seconds = seconds < 10 ? "0" + seconds : seconds;

        // Update the timer display
        displayElement.textContent = minutes + ":" + seconds;
        console.log('Timer update:', minutes + ":" + seconds);

        // Check if the timer has run out
        if (--timer < 0) {
            clearInterval(interval);
            displayElement.textContent = "TIME'S UP";
            displayElement.style.color = "red"; // Make it obvious

            // !!! THIS IS THE AUTO-SUBMIT !!!
            console.log('Time\'s up! Auto-submitting exam...');
            alert("Time's up! Your exam will now be submitted."); // Give user a heads-up
            if (formElement) {
                formElement.submit();
            }
        }
    }, 1000); // Update every second
    
    // Return interval ID for potential cleanup
    return interval;
}

