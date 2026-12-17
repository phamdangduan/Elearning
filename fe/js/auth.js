// js/auth.js
document.addEventListener('DOMContentLoaded', () => {
    const API_BASE = window.Api ? window.Api.BASE : 'http://localhost:8080';

    // ── COMMON OVERLAYS & HELPERS ──
    const loadingOverlay = document.getElementById('loadingOverlay');
    const loaderArea = document.getElementById('loaderArea');
    const successArea = document.getElementById('successArea');
    const loadingText = document.getElementById('loadingText');

    function showInputError(inputEl, errorEl, message) {
        if (inputEl && errorEl) {
            errorEl.textContent = message;
            errorEl.style.display = 'block';
            inputEl.style.borderColor = 'var(--error)';
        }
    }

    function hideInputError(inputEl, errorEl) {
        if (inputEl && errorEl) {
            errorEl.style.display = 'none';
            inputEl.style.borderColor = '';
        }
    }

    function showLoadingOverlay(text = "Đang xử lý...") {
        if (loadingOverlay) {
            loadingOverlay.style.display = 'flex';
            loaderArea.style.display = 'flex';
            successArea.style.display = 'none';
            if (loadingText) loadingText.textContent = text;
        }
    }

    function hideLoadingOverlay() {
        if (loadingOverlay) {
            loadingOverlay.style.display = 'none';
        }
    }

    function showSuccessOverlay(message) {
        if (loadingOverlay) {
            loaderArea.style.display = 'none';
            successArea.style.display = 'flex';
            const successText = successArea.querySelector('.auth-loading-text');
            if (successText) {
                successText.textContent = message;
            }
        }
    }

    function shakeFormCard() {
        const card = document.querySelector('.auth-card-container');
        if (card) {
            card.style.animation = 'none';
            void card.offsetWidth; // Trigger reflow
            card.style.animation = 'shake 0.4s ease';
        }
    }

    function saveAuthData(token, refreshToken, userId, name, email, role) {
        localStorage.setItem('authToken', token);
        localStorage.setItem('token', token);
        localStorage.setItem('refreshToken', refreshToken || '');
        localStorage.setItem('userId', userId);
        localStorage.setItem('userName', name || email.split('@')[0]);
        localStorage.setItem('userEmail', email);
        localStorage.setItem('userRole', role || 'STUDENT');
    }

    // Trang cần quay lại sau khi đăng nhập (?redirect=student/course-detail.html?id=...).
    // Chỉ nhận đường dẫn nội bộ dạng "thư-mục/trang.html" để tránh bị chuyển sang trang lạ,
    // và chỉ khi khu vực (student/teacher/admin) khớp với vai trò của tài khoản.
    function getSafeRedirect(role) {
        const redirect = new URLSearchParams(window.location.search).get('redirect');
        if (!redirect || !/^[\w\-]+(\/[\w\-]+)?\.html(\?.*)?$/.test(redirect)) return null;
        const area = redirect.includes('/') ? redirect.split('/')[0] : null;
        const areaRole = { student: 'STUDENT', teacher: 'TEACHER', admin: 'ADMIN' };
        if (area && areaRole[area] !== role) return null;
        return redirect;
    }

    // ── 1. LOGIN FORM LOGIC ──
    const loginForm = document.getElementById('loginForm');
    if (loginForm) {
        const emailInput = document.getElementById('email');
        const passwordInput = document.getElementById('password');
        const emailError = document.getElementById('emailError');
        const passwordError = document.getElementById('passwordError');
        const togglePasswordBtn = document.getElementById('togglePassword');

        // Toggle Password Visibility
        if (togglePasswordBtn && passwordInput) {
            togglePasswordBtn.addEventListener('click', () => {
                const isPassword = passwordInput.getAttribute('type') === 'password';
                passwordInput.setAttribute('type', isPassword ? 'text' : 'password');
                const icon = togglePasswordBtn.querySelector('i');
                if (icon) {
                    icon.className = isPassword ? 'far fa-eye-slash' : 'far fa-eye';
                }
            });
        }

        // Realtime input resets
        emailInput?.addEventListener('input', () => hideInputError(emailInput, emailError));
        passwordInput?.addEventListener('input', () => hideInputError(passwordInput, passwordError));

        loginForm.addEventListener('submit', async (e) => {
            e.preventDefault();

            let isValid = true;
            const emailValue = emailInput.value.trim();
            const passwordValue = passwordInput.value;

            // Email Regex check
            const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
            if (!emailValue) {
                showInputError(emailInput, emailError, "Vui lòng nhập địa chỉ email.");
                isValid = false;
            } else if (!emailRegex.test(emailValue)) {
                showInputError(emailInput, emailError, "Định dạng email không hợp lệ (Ví dụ: name@domain.com).");
                isValid = false;
            }

            // Password Length check
            if (!passwordValue) {
                showInputError(passwordInput, passwordError, "Vui lòng nhập mật khẩu.");
                isValid = false;
            } else if (passwordValue.length < 6) {
                showInputError(passwordInput, passwordError, "Mật khẩu phải chứa ít nhất 6 ký tự.");
                isValid = false;
            }

            if (!isValid) {
                shakeFormCard();
                return;
            }

            showLoadingOverlay("Đang xác thực thông tin...");

            try {
                const response = await fetch(`${API_BASE}/api/auth/login`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        email: emailValue,
                        password: passwordValue
                    })
                });

                const data = await response.json();

                if (response.ok && data.token) {
                    saveAuthData(data.token, data.refreshToken, data.userId, data.name, data.email, data.role);
                    showSuccessOverlay("Đăng nhập thành công!");
                    setTimeout(() => {
                        const redirect = getSafeRedirect(data.role);
                        if (redirect) {
                            window.location.href = redirect;
                        } else if (data.role === 'TEACHER') {
                            window.location.href = 'teacher/index.html';
                        } else if (data.role === 'ADMIN') {
                            window.location.href = 'admin/index.html';
                        } else {
                            window.location.href = 'student/profile.html';
                        }
                    }, 1600);
                } else {
                    hideLoadingOverlay();
                    const message = data.message || "Tài khoản hoặc mật khẩu không chính xác.";
                    if (message.toLowerCase().includes('email')) {
                        showInputError(emailInput, emailError, message);
                    } else {
                        showInputError(passwordInput, passwordError, message);
                    }
                    shakeFormCard();
                }
            } catch (error) {
                console.error("Không kết nối được máy chủ khi đăng nhập", error);
                hideLoadingOverlay();
                showInputError(passwordInput, passwordError, "Không kết nối được máy chủ. Vui lòng thử lại sau.");
                shakeFormCard();
            }
        });
    }

    // ── 2. REGISTER FORM LOGIC ──
    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        const firstNameInput = document.getElementById('firstName');
        const lastNameInput = document.getElementById('lastName');
        const regEmailInput = document.getElementById('regEmail');
        const phoneInput = document.getElementById('phone');
        const roleSelect = document.getElementById('role');
        const regPasswordInput = document.getElementById('regPassword');
        const confirmPasswordInput = document.getElementById('confirmPassword');
        const termsCheckbox = document.getElementById('terms');

        const firstNameError = document.getElementById('firstNameError');
        const lastNameError = document.getElementById('lastNameError');
        const regEmailError = document.getElementById('regEmailError');
        const phoneError = document.getElementById('phoneError');
        const roleError = document.getElementById('roleError');
        const regPasswordError = document.getElementById('regPasswordError');
        const confirmPasswordError = document.getElementById('confirmPasswordError');
        const termsError = document.getElementById('termsError');

        const togglePasswordBtn = document.getElementById('togglePassword');
        const toggleConfirmPasswordBtn = document.getElementById('toggleConfirmPassword');

        // Toggle Password Visibility
        if (togglePasswordBtn && regPasswordInput) {
            togglePasswordBtn.addEventListener('click', () => {
                const isPassword = regPasswordInput.getAttribute('type') === 'password';
                regPasswordInput.setAttribute('type', isPassword ? 'text' : 'password');
                const icon = togglePasswordBtn.querySelector('i');
                if (icon) {
                    icon.className = isPassword ? 'far fa-eye-slash' : 'far fa-eye';
                }
            });
        }

        // Toggle Confirm Password Visibility
        if (toggleConfirmPasswordBtn && confirmPasswordInput) {
            toggleConfirmPasswordBtn.addEventListener('click', () => {
                const isPassword = confirmPasswordInput.getAttribute('type') === 'password';
                confirmPasswordInput.setAttribute('type', isPassword ? 'text' : 'password');
                const icon = toggleConfirmPasswordBtn.querySelector('i');
                if (icon) {
                    icon.className = isPassword ? 'far fa-eye-slash' : 'far fa-eye';
                }
            });
        }

        // Password Strength calculation
        regPasswordInput?.addEventListener('input', () => {
            const val = regPasswordInput.value;
            const strengthContainer = document.getElementById('strengthContainer');
            const strengthFill = document.getElementById('strengthFill');
            const strengthText = document.getElementById('strengthText');
            
            if (val.length === 0) {
                strengthContainer.style.display = 'none';
                return;
            }
            
            strengthContainer.style.display = 'block';
            
            let score = 0;
            if (val.length >= 6) score++;
            if (val.length >= 10) score++;
            if (/[A-Z]/.test(val)) score++;
            if (/[0-9]/.test(val)) score++;
            if (/[^A-Za-z0-9]/.test(val)) score++;
            
            let text = 'Mật khẩu yếu';
            let color = 'var(--error)';
            let width = '33%';
            
            if (score >= 4) {
                text = 'Mật khẩu mạnh';
                color = 'var(--success)';
                width = '100%';
            } else if (score >= 2) {
                text = 'Mật khẩu trung bình';
                color = '#f59e0b';
                width = '66%';
            }
            
            strengthFill.style.width = width;
            strengthFill.style.backgroundColor = color;
            strengthText.innerHTML = `<i class="fas fa-circle-info" style="color:${color}"></i> <span style="color:${color}">${text}</span>`;
        });

        // Realtime Input validation resets
        firstNameInput?.addEventListener('input', () => hideInputError(firstNameInput, firstNameError));
        lastNameInput?.addEventListener('input', () => hideInputError(lastNameInput, lastNameError));
        regEmailInput?.addEventListener('input', () => hideInputError(regEmailInput, regEmailError));
        phoneInput?.addEventListener('input', () => hideInputError(phoneInput, phoneError));
        roleSelect?.addEventListener('change', () => hideInputError(roleSelect, roleError));
        regPasswordInput?.addEventListener('input', () => hideInputError(regPasswordInput, regPasswordError));
        confirmPasswordInput?.addEventListener('input', () => hideInputError(confirmPasswordInput, confirmPasswordError));
        termsCheckbox?.addEventListener('change', () => {
            if (termsCheckbox.checked) {
                termsError.style.display = 'none';
            }
        });

        // Submit Handler
        registerForm.addEventListener('submit', async (e) => {
            e.preventDefault();

            let isValid = true;
            const firstName = firstNameInput.value.trim();
            const lastName = lastNameInput.value.trim();
            const email = regEmailInput.value.trim();
            // Bỏ khoảng trắng, gạch nối, ngoặc để kiểm tra và gửi cùng một giá trị
            const phone = phoneInput.value.trim().replace(/[\s\-\(\)]/g, '');
            const role = roleSelect.value;
            const password = regPasswordInput.value;
            const confirmPassword = confirmPasswordInput.value;

            // First Name Validate
            if (!firstName) {
                showInputError(firstNameInput, firstNameError, "Vui lòng nhập họ của bạn.");
                isValid = false;
            }

            // Last Name Validate
            if (!lastName) {
                showInputError(lastNameInput, lastNameError, "Vui lòng nhập tên của bạn.");
                isValid = false;
            }

            // Email Regex check
            const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
            if (!email) {
                showInputError(regEmailInput, regEmailError, "Vui lòng nhập địa chỉ email.");
                isValid = false;
            } else if (!emailRegex.test(email)) {
                showInputError(regEmailInput, regEmailError, "Định dạng email không hợp lệ.");
                isValid = false;
            }

            // Phone check — cùng quy tắc với BE (RegisterRequest): 0xxxxxxxxx hoặc +84xxxxxxxxx
            const phoneRegex = /^(\+?84|0)\d{9}$/;
            if (!phone) {
                showInputError(phoneInput, phoneError, "Vui lòng nhập số điện thoại.");
                isValid = false;
            } else if (!phoneRegex.test(phone)) {
                showInputError(phoneInput, phoneError, "Số điện thoại gồm 10 số, bắt đầu bằng 0 (hoặc +84).");
                isValid = false;
            }

            // Role check
            if (!role) {
                showInputError(roleSelect, roleError, "Vui lòng chọn vai trò.");
                isValid = false;
            }

            // Password length check
            if (!password) {
                showInputError(regPasswordInput, regPasswordError, "Vui lòng nhập mật khẩu.");
                isValid = false;
            } else if (password.length < 6) {
                showInputError(regPasswordInput, regPasswordError, "Mật khẩu phải chứa ít nhất 6 ký tự.");
                isValid = false;
            }

            // Password match check
            if (!confirmPassword) {
                showInputError(confirmPasswordInput, confirmPasswordError, "Vui lòng xác nhận mật khẩu.");
                isValid = false;
            } else if (password !== confirmPassword) {
                showInputError(confirmPasswordInput, confirmPasswordError, "Mật khẩu xác nhận không khớp.");
                isValid = false;
            }

            // Terms check
            if (!termsCheckbox.checked) {
                termsError.style.display = 'block';
                isValid = false;
            }

            if (!isValid) {
                shakeFormCard();
                return;
            }

            showLoadingOverlay("Đang khởi tạo tài khoản...");

            try {
                const response = await fetch(`${API_BASE}/api/auth/register`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        firstName,
                        lastName,
                        email,
                        phone,
                        password,
                        confirmPassword,
                        role
                    })
                });

                const data = await response.json();

                if (response.ok) {
                    showSuccessOverlay("Đăng ký tài khoản thành công!");
                    setTimeout(() => {
                        window.location.href = 'login.html';
                    }, 2000);
                } else {
                    hideLoadingOverlay();
                    let errMsg = "Không thể đăng ký tài khoản.";
                    
                    if (data.result && Array.isArray(data.result)) {
                        errMsg = data.result.join('\n');
                    } else if (data.message) {
                        errMsg = data.message;
                    }
                    
                    if (errMsg.toLowerCase().includes('email')) {
                        showInputError(regEmailInput, regEmailError, errMsg);
                    } else if (errMsg.toLowerCase().includes('phone') || errMsg.toLowerCase().includes('điện thoại')) {
                        showInputError(phoneInput, phoneError, errMsg);
                    } else {
                        alert(errMsg);
                    }
                    shakeFormCard();
                }
            } catch (error) {
                console.error("Không kết nối được máy chủ khi đăng ký", error);
                hideLoadingOverlay();
                alert("Không kết nối được máy chủ. Vui lòng thử lại sau.");
                shakeFormCard();
            }
        });
    }

    // ── 3. FORGOT PASSWORD (OTP) ──
    // BE chưa gửi email thật: mã OTP được in ra log của server Spring Boot.
    const forgotLink = document.getElementById('forgotPasswordLink');
    const forgotModal = document.getElementById('forgotModal');
    if (forgotLink && forgotModal) {
        const step1 = document.getElementById('forgotStep1');
        const step2 = document.getElementById('forgotStep2');
        const emailEl = document.getElementById('forgotEmail');
        const otpEl = document.getElementById('forgotOtp');
        const newPwdEl = document.getElementById('forgotNewPwd');
        const confirmPwdEl = document.getElementById('forgotConfirmPwd');
        const msg1 = document.getElementById('forgotMsg1');
        const msg2 = document.getElementById('forgotMsg2');
        const sendBtn = document.getElementById('forgotSendBtn');
        const resetBtn = document.getElementById('forgotResetBtn');
        const resendBtn = document.getElementById('forgotResend');
        const RESEND_SECONDS = 60; // khớp thời gian chờ gửi lại mã ở BE (OtpService)
        let resendTimer = null;
        let forgotEmail = '';

        const setMsg = (el, text, ok = false) => {
            el.textContent = text || '';
            el.classList.toggle('ok', ok);
        };

        // Lỗi validate (@Valid) trả danh sách message trong result; lỗi nghiệp vụ trả message
        const readError = (data, fallback) =>
            (Array.isArray(data?.result) && data.result.join(' ')) || data?.message || fallback;

        const setBusy = (btn, busy, label) => {
            btn.disabled = busy;
            btn.querySelector('span').textContent = busy ? 'Đang xử lý...' : label;
        };

        const startResendCountdown = () => {
            clearInterval(resendTimer);
            let left = RESEND_SECONDS;
            resendBtn.disabled = true;
            resendBtn.textContent = `Gửi lại mã (${left}s)`;
            resendTimer = setInterval(() => {
                left--;
                if (left <= 0) {
                    clearInterval(resendTimer);
                    resendBtn.disabled = false;
                    resendBtn.textContent = 'Gửi lại mã';
                } else {
                    resendBtn.textContent = `Gửi lại mã (${left}s)`;
                }
            }, 1000);
        };

        const openModal = () => {
            step1.hidden = false;
            step2.hidden = true;
            setMsg(msg1, '');
            setMsg(msg2, '');
            emailEl.value = document.getElementById('email')?.value.trim() || '';
            forgotModal.hidden = false;
            emailEl.focus();
        };

        const closeModal = () => {
            forgotModal.hidden = true;
            clearInterval(resendTimer);
        };

        const sendOtp = async () => {
            const res = await fetch(`${API_BASE}/api/auth/forgot-password/send-otp?email=${encodeURIComponent(forgotEmail)}`, {
                method: 'POST'
            });
            const data = await res.json().catch(() => ({}));
            if (!res.ok) throw new Error(readError(data, 'Không gửi được mã OTP.'));
            return data;
        };

        forgotLink.addEventListener('click', (e) => {
            e.preventDefault();
            openModal();
        });
        document.getElementById('forgotClose').addEventListener('click', closeModal);
        forgotModal.addEventListener('click', (e) => {
            if (e.target === forgotModal) closeModal();
        });
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && !forgotModal.hidden) closeModal();
        });

        // Bước 1: gửi OTP
        step1.addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = emailEl.value.trim();
            if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
                setMsg(msg1, 'Vui lòng nhập email hợp lệ.');
                return;
            }
            forgotEmail = email;
            setBusy(sendBtn, true, 'Gửi mã OTP');
            setMsg(msg1, '');
            try {
                await sendOtp();
                document.getElementById('forgotEmailShow').textContent = email;
                step1.hidden = true;
                step2.hidden = false;
                setMsg(msg2, 'Đã gửi mã OTP. Vui lòng kiểm tra email.', true);
                startResendCountdown();
                otpEl.focus();
            } catch (err) {
                setMsg(msg1, err.message || 'Không kết nối được máy chủ.');
            } finally {
                setBusy(sendBtn, false, 'Gửi mã OTP');
            }
        });

        // Gửi lại mã
        resendBtn.addEventListener('click', async () => {
            resendBtn.disabled = true;
            try {
                await sendOtp();
                setMsg(msg2, 'Đã gửi lại mã OTP mới.', true);
                startResendCountdown();
            } catch (err) {
                setMsg(msg2, err.message || 'Không kết nối được máy chủ.');
                resendBtn.disabled = false;
            }
        });

        // Bước 2: xác nhận OTP + đặt mật khẩu mới
        step2.addEventListener('submit', async (e) => {
            e.preventDefault();
            const otp = otpEl.value.trim();
            const newPassword = newPwdEl.value;
            if (!/^\d{6}$/.test(otp)) {
                setMsg(msg2, 'Mã OTP gồm 6 chữ số.');
                return;
            }
            if (newPassword.length < 6) {
                setMsg(msg2, 'Mật khẩu mới phải có ít nhất 6 ký tự.');
                return;
            }
            if (newPassword !== confirmPwdEl.value) {
                setMsg(msg2, 'Mật khẩu nhập lại không khớp.');
                return;
            }

            setBusy(resetBtn, true, 'Đổi mật khẩu');
            setMsg(msg2, '');
            try {
                const res = await fetch(`${API_BASE}/api/auth/forgot-password/reset`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ email: forgotEmail, otp, newPassword })
                });
                const data = await res.json().catch(() => ({}));
                if (!res.ok) throw new Error(readError(data, 'Đổi mật khẩu thất bại.'));

                closeModal();
                alert(data.message || 'Đổi mật khẩu thành công! Vui lòng đăng nhập bằng mật khẩu mới.');
                const loginEmail = document.getElementById('email');
                if (loginEmail) loginEmail.value = forgotEmail;
                document.getElementById('password')?.focus();
            } catch (err) {
                setMsg(msg2, err.message || 'Không kết nối được máy chủ.');
            } finally {
                setBusy(resetBtn, false, 'Đổi mật khẩu');
            }
        });
    }
});
