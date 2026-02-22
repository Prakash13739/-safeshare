document.addEventListener('DOMContentLoaded', () => {
    // --- Send Section Elements ---
    const dropZone = document.getElementById('drop-zone');
    const fileInput = document.getElementById('fileInput');
    const fileInfo = document.getElementById('file-info');
    const fileNameDisplay = document.getElementById('file-name');
    const clearFileBtn = document.getElementById('clearFile');
    const uploadBtn = document.getElementById('uploadBtn');
    const uploadResult = document.getElementById('uploadResult');
    const generatedCodeDisplay = document.getElementById('generatedCode');
    const copyBtn = document.getElementById('copyBtn');

    // --- Receive Section Elements ---
    const codeInput = document.getElementById('codeInput');
    const downloadBtn = document.getElementById('downloadBtn');
    const downloadMessage = document.getElementById('downloadMessage');

    let selectedFile = null;

    // --- Drag and Drop Logic (Only if dropZone exists) ---
    if (dropZone && fileInput) {
        // Removed manual click trigger for better responsiveness (now handled by CSS overlay)

        dropZone.addEventListener('dragover', (e) => {
            e.preventDefault();
            dropZone.classList.add('drop-zone--over');
        });

        ['dragleave', 'dragend'].forEach(type => {
            dropZone.addEventListener(type, () => {
                dropZone.classList.remove('drop-zone--over');
            });
        });

        dropZone.addEventListener('drop', (e) => {
            e.preventDefault();
            dropZone.classList.remove('drop-zone--over');
            if (e.dataTransfer.files.length) {
                handleFiles(e.dataTransfer.files[0]);
            }
        });

        fileInput.addEventListener('change', (e) => {
            if (fileInput.files.length) {
                handleFiles(fileInput.files[0]);
            }
        });
    }

    function handleFiles(file) {
        selectedFile = file;
        if (fileNameDisplay) fileNameDisplay.textContent = file.name;
        if (dropZone) dropZone.classList.add('hidden');
        if (fileInfo) fileInfo.classList.remove('hidden');
        if (uploadBtn) uploadBtn.disabled = false;
        if (uploadResult) uploadResult.classList.add('hidden');
    }

    if (clearFileBtn) {
        clearFileBtn.addEventListener('click', () => {
            selectedFile = null;
            if (fileInput) fileInput.value = '';
            if (dropZone) dropZone.classList.remove('hidden');
            if (fileInfo) fileInfo.classList.add('hidden');
            if (uploadBtn) uploadBtn.disabled = true;
        });
    }

    // --- Upload Logic ---
    if (uploadBtn) {
        uploadBtn.addEventListener('click', async () => {
            if (!selectedFile) return;

            uploadBtn.disabled = true;

            const isImage = selectedFile.type.startsWith('image/');
            if (isImage) {
                uploadBtn.innerHTML = '<i class="fas fa-shield-alt fa-spin"></i> Checking Security...';
            } else {
                uploadBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Encrypting...';
            }

            const emailInput = document.getElementById('emailInput') ? document.getElementById('emailInput').value : '';
            const whatsappInput = document.getElementById('whatsappInput') ? document.getElementById('whatsappInput').value : '';

            const formData = new FormData();
            formData.append('file', selectedFile);
            if (emailInput) {
                formData.append('email', emailInput);
            }
            if (whatsappInput) {
                formData.append('whatsapp', whatsappInput);
            }

            try {
                const response = await fetch('/api/files/upload', {
                    method: 'POST',
                    body: formData
                });

                if (!response.ok) {
                    const errorData = await response.json();
                    throw new Error(errorData.error || 'Upload failed');
                }

                const data = await response.json();
                const code = data.code;
                if (generatedCodeDisplay) generatedCodeDisplay.textContent = code;
                if (uploadResult) uploadResult.classList.remove('hidden');

                // Show encryption & expiry info
                const expiryInfo = document.getElementById('expiryInfo');
                if (expiryInfo && data.expiresAt) {
                    expiryInfo.innerHTML = `<i class="fas fa-clock"></i> Expires: <strong>${data.expiresAt}</strong> &nbsp;|&nbsp; <i class="fas fa-lock"></i> <span style="color:#00e5ff">${data.encryption || 'AES-256-GCM'}</span>`;
                    expiryInfo.classList.remove('hidden');
                }

                // Show email sent confirmation
                const emailSentMsg = document.getElementById('emailSentMsg');
                if (emailInput && emailSentMsg) {
                    emailSentMsg.classList.remove('hidden');
                }

                // --- WhatsApp Share Link ---
                const waShareContainer = document.getElementById('waShareContainer');
                const waShareBtn = document.getElementById('waShareBtn');
                if (waShareContainer && waShareBtn) {
                    if (whatsappInput) {
                        const cleanPhone = whatsappInput.replace(/\D/g, '');
                        // If standard port is implied or hidden, just use origin.
                        // Assuming receiver.html is the target for the link? Or index?
                        // The user likely wants the *Download Link* to point to the receiver page with the code.
                        const siteUrl = window.location.origin;
                        const magicLink = `${siteUrl}/receiver.html?code=${code}`;
                        const message = encodeURIComponent(`SafeShare: Your file access code for "${selectedFile.name}" is: ${code}\n\nDownload Link: ${magicLink}`);
                        waShareBtn.href = `https://wa.me/${cleanPhone}?text=${message}`;
                        waShareContainer.classList.remove('hidden');
                    } else {
                        waShareContainer.classList.add('hidden');
                    }
                }

                uploadBtn.innerHTML = '<i class="fas fa-check"></i> Uploaded';

                // --- Start Real-Time Download Counter Polling ---
                startDownloadPolling(code);

            } catch (error) {
                alert('Error sending file: ' + error.message);
                uploadBtn.innerHTML = '<i class="fas fa-upload"></i> Encrypt & Upload';
                uploadBtn.disabled = false;
            }
        });
    }

    // --- Real-Time Download Counter ---
    let pollingInterval = null;

    function startDownloadPolling(code) {
        const countEl = document.getElementById('downloadCount');
        const statusEl = document.getElementById('liveStatus');
        if (!countEl) return;

        // Clear any existing polling
        if (pollingInterval) clearInterval(pollingInterval);

        // Poll immediately, then every 5 seconds
        fetchDownloadStats(code, countEl, statusEl);
        pollingInterval = setInterval(() => {
            fetchDownloadStats(code, countEl, statusEl);
        }, 5000);
    }

    async function fetchDownloadStats(code, countEl, statusEl) {
        try {
            const response = await fetch(`/api/files/stats/${code}`);
            if (response.ok) {
                const stats = await response.json();
                const newCount = stats.downloadCount || 0;
                animateCounter(countEl, parseInt(countEl.textContent) || 0, newCount);
                if (statusEl) {
                    statusEl.innerHTML = `<span class="pulse-dot"></span> Live — ${newCount} download${newCount !== 1 ? 's' : ''}`;
                }
            }
        } catch (e) {
            console.log('Stats fetch error:', e);
        }
    }

    function animateCounter(el, from, to) {
        if (from === to) return;
        const duration = 500;
        const startTime = performance.now();
        function update(currentTime) {
            const elapsed = currentTime - startTime;
            const progress = Math.min(elapsed / duration, 1);
            const current = Math.round(from + (to - from) * progress);
            el.textContent = current;
            if (progress < 1) requestAnimationFrame(update);
        }
        requestAnimationFrame(update);
    }

    // --- Copy Code Logic ---
    if (copyBtn) {
        copyBtn.addEventListener('click', () => {
            const code = generatedCodeDisplay.textContent;
            navigator.clipboard.writeText(code).then(() => {
                const originalIcon = copyBtn.innerHTML;
                copyBtn.innerHTML = '<i class="fas fa-check"></i>';
                setTimeout(() => {
                    copyBtn.innerHTML = originalIcon;
                }, 2000);
            });
        });
    }

    // --- Receive Logic ---
    if (codeInput && downloadBtn) {
        codeInput.addEventListener('input', () => {
            downloadBtn.disabled = codeInput.value.length !== 6;
            if (downloadMessage) downloadMessage.classList.add('hidden');
        });

        downloadBtn.addEventListener('click', async () => {
            const code = codeInput.value;
            if (code.length !== 6) return;

            downloadBtn.disabled = true;
            downloadBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Decrypting...';

            try {
                const response = await fetch(`/api/files/download/${code}`);

                if (!response.ok) {
                    const errorData = await response.json();
                    throw new Error(errorData.error || 'Download failed');
                }

                const blob = await response.blob();
                const downloadUrl = window.URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = downloadUrl;

                const disposition = response.headers.get('Content-Disposition');
                let filename = 'downloaded-file';
                if (disposition && disposition.indexOf('attachment') !== -1) {
                    const filenameRegex = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/;
                    const matches = filenameRegex.exec(disposition);
                    if (matches != null && matches[1]) {
                        filename = matches[1].replace(/['"]/g, '');
                    }
                }

                a.download = filename;
                document.body.appendChild(a);
                a.click();
                window.URL.revokeObjectURL(downloadUrl);
                a.remove();

                downloadBtn.innerHTML = '<i class="fas fa-unlock"></i> Decrypt & Download';
                downloadBtn.disabled = false;
                if (downloadMessage) {
                    downloadMessage.textContent = '';
                    downloadMessage.classList.add('hidden');
                }

            } catch (error) {
                if (downloadMessage) {
                    downloadMessage.textContent = error.message;
                    downloadMessage.classList.remove('hidden');
                    downloadMessage.classList.add('error');
                }
                downloadBtn.innerHTML = '<i class="fas fa-unlock"></i> Decrypt & Download';
                downloadBtn.disabled = false;
            }
        });

        // --- Magic Link Logic (Auto-fill from URL) ---
        const urlParams = new URLSearchParams(window.location.search);
        const urlCode = urlParams.get('code');
        if (urlCode && codeInput) {
            codeInput.value = urlCode;
            // Optionally auto-click download or just let user click
            // downloadBtn.click();
            downloadBtn.disabled = false;
        }
    }
});
