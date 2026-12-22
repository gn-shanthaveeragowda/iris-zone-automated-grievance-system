(function () {
  'use strict';
  // Translated UI strings are supplied by the server (see the IRIS_I18N script in complaint.html);
  // the English text below is the fallback if that object is missing.
  const I = window.IRIS_I18N || {};
  const T = (key, fallback) => (typeof I[key] === 'string' && I[key] ? I[key] : fallback);

  let stream = null;
  const form = document.querySelector('#complaintForm');
  if (!form) return;

  const video = document.querySelector('#camera');
  const canvas = document.querySelector('#canvas');
  const preview = document.querySelector('#preview');
  const input = document.querySelector('#evidence');
  const submitButton = form.querySelector('button[type="submit"]');
  const sourceInputs = document.querySelectorAll('input[name="complaintSource"]');
  const captureSection = document.querySelector('#captureSection');
  const uploadSection = document.querySelector('#uploadSection');
  const locationSection = document.querySelector('#locationSection');
  const wardSelectionSection = document.querySelector('#wardSelectionSection');
  const captureStatus = document.querySelector('#captureStatus');
  const cameraSelect = document.querySelector('#cameraSelect');
  const gpsStatus = document.querySelector('#gpsStatus');
  const latInput = document.querySelector('#latitude');
  const lonInput = document.querySelector('#longitude');
  const wardSelect = document.querySelector('#wardId');
  const clientError = document.querySelector('#clientError');
  const ALLOWED = ['image/jpeg', 'image/png', 'image/webp'];
  const MAX_BYTES = 10 * 1024 * 1024;

  function showError(message) {
    if (!clientError) { alert(message); return; }
    clientError.textContent = message;
    clientError.hidden = false;
    clientError.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }
  function clearError() { if (clientError) { clientError.hidden = true; clientError.textContent = ''; } }

  function stopStream() {
    if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null; }
  }

  function trigger(el) {
    if (!el) return;
    el.classList.remove('fade-section');
    void el.offsetWidth;
    el.classList.add('fade-section');
  }

  function currentSource() {
    return document.querySelector('input[name="complaintSource"]:checked')?.value || 'CAMERA_CAPTURE';
  }

  function resetEvidence() {
    if (input) input.value = '';
    if (preview) { preview.hidden = true; preview.removeAttribute('src'); }
    if (captureStatus) captureStatus.hidden = true;
    if (video) video.hidden = true;
    if (cameraSelect) {
      cameraSelect.hidden = true;
      cameraSelect.value = '';
    }
    stopStream();
  }

  function updateSourceUI() {
    const upload = currentSource() === 'FILE_UPLOAD';
    clearError();
    resetEvidence();
    const cameraLabel = document.querySelector('.camera-frame span');
    if (cameraLabel && !upload) cameraLabel.hidden = false;

    if (captureSection) captureSection.style.display = upload ? 'none' : 'block';
    if (uploadSection) uploadSection.style.display = upload ? 'block' : 'none';
    if (locationSection) locationSection.style.display = upload ? 'none' : 'block';
    if (wardSelectionSection) wardSelectionSection.style.display = upload ? 'block' : 'none';
    trigger(upload ? uploadSection : captureSection);
    trigger(upload ? wardSelectionSection : locationSection);

    if (wardSelect) {
      wardSelect.required = upload;
      if (!upload) wardSelect.value = '';
    }
    if (upload) {
      if (latInput) latInput.value = '';
      if (lonInput) lonInput.value = '';
      if (gpsStatus) {
        gpsStatus.textContent = T('gpsNotRequired', 'GPS is not required for file uploads.');
        gpsStatus.className = 'muted';
      }
    } else if (!latInput.value || !lonInput.value) {
      if (gpsStatus) {
        gpsStatus.textContent = T('gpsWaiting', 'Waiting for location');
        gpsStatus.className = 'muted';
      }
    }
  }

  sourceInputs.forEach(r => r.addEventListener('change', updateSourceUI));

  input?.addEventListener('change', () => {
    const file = input.files && input.files[0];
    if (!file) return;
    if (!ALLOWED.includes(file.type)) {
      input.value = '';
      return showError(T('chooseImageType', 'Choose a JPEG, PNG, or WebP image.'));
    }
    if (file.size > MAX_BYTES) {
      input.value = '';
      return showError(T('imageTooLarge', 'The image is larger than 10 MB. Please choose a smaller file.'));
    }
    clearError();
    if (preview) { preview.src = URL.createObjectURL(file); preview.hidden = false; }
    if (video) video.hidden = true;
    stopStream();
    document.querySelector('.camera-frame span')?.setAttribute('hidden', '');
  });

  async function getCameras() {
    const devices = await navigator.mediaDevices.enumerateDevices();
    return devices.filter(device => device.kind === 'videoinput');
  }

  async function startSelectedCamera(deviceId) {
    stopStream();
    stream = await navigator.mediaDevices.getUserMedia({
      video: { deviceId: { exact: deviceId } },
      audio: false
    });

    video.srcObject = stream;
    video.hidden = false;
    if (preview) preview.hidden = true;
    if (captureStatus) captureStatus.hidden = true;
    document.querySelector('.camera-frame span')?.setAttribute('hidden', '');
  }

  document.querySelector('#startCamera')?.addEventListener('click', async () => {
    clearError();

    if (!navigator.mediaDevices?.getUserMedia || !navigator.mediaDevices?.enumerateDevices) {
      return showError(T('cameraUnavailable', 'Camera is not available. Please use a supported browser on localhost or HTTPS.'));
    }

    stopStream();
    if (video) {
      video.srcObject = null;
      video.hidden = true;
    }
    cameraSelect.hidden = true;
    cameraSelect.value = '';

    try {
      const permissionStream = await navigator.mediaDevices.getUserMedia({
        video: true,
        audio: false
      });
      permissionStream.getTracks().forEach(track => track.stop());

      const cameras = await getCameras();
      if (!cameras.length) return showError(T('noCamera', 'No camera was found.'));

      cameraSelect.innerHTML = '';
      const placeholder = document.createElement('option');
      placeholder.value = '';
      placeholder.textContent = T('chooseCamera', 'Choose a camera...');
      placeholder.selected = true;
      cameraSelect.appendChild(placeholder);

      cameras.forEach((camera, index) => {
        const option = document.createElement('option');
        option.value = camera.deviceId;
        option.textContent = camera.label || `${T('cameraN', 'Camera')} ${index + 1}`;
        cameraSelect.appendChild(option);
      });

      cameraSelect.hidden = false;
    } catch (error) {
      console.error(error);
      showError(T('cameraAccessFailed', 'Camera access failed. Please allow camera permission and try again.'));
    }
  });

  cameraSelect?.addEventListener('change', async () => {
    if (!cameraSelect.value) return;
    clearError();
    try {
      await startSelectedCamera(cameraSelect.value);
    } catch (error) {
      console.error(error);
      showError(T('cameraStartFailed', 'Could not start the selected camera. Please choose another camera.'));
    }
  });

  document.querySelector('#capture')?.addEventListener('click', () => {
    clearError();
    if (!stream || !video?.videoWidth) {
      return showError(T('startCameraFirst', 'Start the camera and wait for the preview first.'));
    }
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    canvas.getContext('2d').drawImage(video, 0, 0);
    canvas.toBlob(blob => {
      if (!blob) return showError(T('captureFailed', 'The browser could not capture the image. Please retake it.'));
      const file = new File([blob], 'camera-evidence.jpg', { type: 'image/jpeg' });
      const transfer = new DataTransfer();
      transfer.items.add(file);
      input.files = transfer.files;
      preview.src = URL.createObjectURL(blob);
      preview.hidden = false;
      video.hidden = true;
      if (captureStatus) captureStatus.hidden = false;
      stopStream();
    }, 'image/jpeg', 0.85);
  });

  document.querySelector('#location')?.addEventListener('click', () => {
    const btn = document.querySelector('#location');
    const original = btn.innerHTML;
    clearError();
    if (!navigator.geolocation) {
      gpsStatus.textContent = T('gpsUnsupported', 'Location is not supported by this browser. Use "Upload File/Image" and select your ward.');
      gpsStatus.className = 'err';
      return;
    }
    btn.disabled = true;
    btn.innerHTML = '<i class="ph ph-spinner-gap"></i> ' + T('fetching', 'Fetching...');
    navigator.geolocation.getCurrentPosition(pos => {
      latInput.value = pos.coords.latitude;
      lonInput.value = pos.coords.longitude;
      gpsStatus.textContent = T('gpsCaptured', '✓ Location captured') + ' (' + pos.coords.latitude.toFixed(5) + ', ' + pos.coords.longitude.toFixed(5) + ')';
      gpsStatus.className = 'ok';
      btn.innerHTML = original;
      btn.disabled = false;
    }, err => {
      latInput.value = '';
      lonInput.value = '';
      gpsStatus.textContent = T('gpsFailedPrefix', 'Could not get your location') + ' (' + (err.message || T('permissionDenied', 'permission denied')) + '). ' + T('gpsFailedSuffix', 'Allow location access, or use "Upload File/Image" and select your ward.');
      gpsStatus.className = 'err';
      btn.innerHTML = original;
      btn.disabled = false;
    }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 });
  });

  form.addEventListener('submit', event => {
    clearError();
    const upload = currentSource() === 'FILE_UPLOAD';
    if (!input.files || !input.files[0]) {
      event.preventDefault();
      return showError(upload ? T('chooseImageUpload', 'Choose an image to upload.') : T('captureFirst', 'Capture the photo evidence with the camera before submitting.'));
    }
    if (upload && (!wardSelect || !wardSelect.value)) {
      event.preventDefault();
      return showError(T('selectWard', 'Please select the ward to which this complaint belongs.'));
    }
    if (!upload && (!latInput.value || !lonInput.value)) {
      event.preventDefault();
      return showError(T('gpsRequired', 'Capture your GPS location before submitting.'));
    }
    if (submitButton) {
      submitButton.disabled = true;
      submitButton.innerHTML = '<i class="ph ph-spinner-gap"></i> ' + T('verifying', 'Verifying & submitting...');
    }
  });

  // Restore UI after a server-side validation error re-rendered the page.
  updateSourceUI();
})();
