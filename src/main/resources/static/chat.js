document.addEventListener('DOMContentLoaded', function () {
    if (!localStorage.getItem('authToken')) {
        window.location.replace('/');
        return;
    }

    var switchIdentityLink = document.querySelector('.sidebar-home-link');
    if (switchIdentityLink) {
        switchIdentityLink.addEventListener('click', function () {
            localStorage.removeItem('authToken');
            localStorage.removeItem('role');
            localStorage.removeItem('memberName');
            localStorage.removeItem('customRole');
        });
    }

    var role = localStorage.getItem('role') || 'GUEST';
    var roleNames = {
        GROOM: '新郎',
        BRIDE: '新娘',
        FATHER: '爸爸',
        MOTHER: '妈妈',
        SIBLING: '兄弟姐妹',
        HOST: '总管',
        OTHER: '其他亲友',
        GUEST: '访客'
    };
    var roleAvatars = {
        GROOM: '🤵',
        BRIDE: '👰',
        FATHER: '👨',
        MOTHER: '👩',
        SIBLING: '🏃',
        HOST: '🎙️',
        OTHER: '👤',
        GUEST: '🙋'
    };

    var customRole = localStorage.getItem('customRole');
    var roleName = role === 'OTHER' && customRole
        ? customRole
        : (roleNames[role] || '访客');
    var roleAvatar = roleAvatars[role] || '🙋';
    var userName = localStorage.getItem('memberName') || roleName;

    setText('sidebar-role', userName);
    setText('topbar-role', userName);
    setText('sidebar-role-description', roleName + ' · 当前工作身份');
    setText('sidebar-avatar', roleAvatar);
    setText('topbar-avatar', roleAvatar);
    setText('ai-role-label', userName + ' · ' + roleName);

    initRoleBackground(role);

    var gamesNav = document.getElementById('nav-games');
    var giftsNav = document.getElementById('nav-gifts');
    if (role === 'SIBLING') {
        gamesNav.hidden = true;
    }
    if (role === 'FATHER' || role === 'MOTHER') {
        giftsNav.hidden = false;
    }

    initSidebarNavigation();
    initSidebarToggle();
    initTaskPage(role, userName);
    if (role === 'FATHER' || role === 'MOTHER') {
        initGiftLedger();
    }
    initAiAssistant(role);
    initGameDirector();
});

function setText(id, text) {
    var element = document.getElementById(id);
    if (element) {
        element.textContent = text;
    }
}

function showToast(message) {
    var container = document.getElementById('toast-container');
    if (!container || !message) {
        return;
    }

    var toast = document.createElement('div');
    toast.className = 'app-toast';
    toast.textContent = message;
    container.appendChild(toast);

    window.setTimeout(function () {
        toast.classList.add('is-hiding');
        window.setTimeout(function () {
            toast.remove();
        }, 260);
    }, 4200);
}

async function parseApiResponse(response) {
    var body = null;
    try {
        body = await response.json();
    } catch (error) {
        body = null;
    }
    var code = body && typeof body.code === 'number' ? body.code : response.status;
    var message = body && body.message
        ? body.message
        : (response.ok ? 'success' : '请求失败，请稍后重试');
    return {
        ok: response.ok && code < 400,
        code: code,
        message: message,
        data: body && Object.prototype.hasOwnProperty.call(body, 'data') ? body.data : null
    };
}

function initRoleBackground(role) {
    if (role !== 'GROOM' && role !== 'BRIDE') {
        return;
    }

    var canvas = document.getElementById('bg-canvas');
    if (!canvas) {
        return;
    }
    var context = canvas.getContext('2d', { alpha: true });
    if (!context) {
        return;
    }

    canvas.hidden = false;
    document.body.classList.add(
        'has-particle-background',
        role === 'GROOM' ? 'groom-particle-background' : 'bride-particle-background'
    );

    var reduceMotion = window.matchMedia
        && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var width = 0;
    var height = 0;
    var dpr = 1;
    var particles = [];
    var butterflies = [];
    var running = false;
    var animationFrameId = 0;
    var lastFrameTime = 0;
    var sampleStartedAt = 0;
    var sampledFrames = 0;
    var initialParticleTarget = 0;
    var isGroom = role === 'GROOM';

    function particleCountForDevice() {
        var mobile = width < 768;
        var cores = navigator.hardwareConcurrency || 4;
        var memory = navigator.deviceMemory || 8;
        var count = mobile ? 50 : 88;

        if (cores <= 4) {
            count *= 0.82;
        }
        if (memory <= 4) {
            count *= 0.8;
        }
        return Math.max(26, Math.min(100, Math.round(count)));
    }

    function randomBetween(min, max) {
        return min + Math.random() * (max - min);
    }

    function heartPoint(particle) {
        var scale = Math.min(width, height) * 0.36;
        var angle = particle.heartAngle;
        var x = 16 * Math.pow(Math.sin(angle), 3);
        var y = 13 * Math.cos(angle)
            - 5 * Math.cos(2 * angle)
            - 2 * Math.cos(3 * angle)
            - Math.cos(4 * angle);
        return {
            x: width / 2 + x / 17 * scale,
            y: height * 0.58 - y / 17 * scale
        };
    }

    function createParticle(initial) {
        if (isGroom) {
            return {
                x: Math.random() * width,
                y: initial ? Math.random() * height : height + randomBetween(12, 80),
                size: randomBetween(0.75, 2.2),
                speed: randomBetween(0.25, 0.68),
                sway: randomBetween(0.15, 0.52),
                phase: Math.random() * Math.PI * 2,
                heartAngle: Math.random() * Math.PI * 2,
                age: initial ? Math.random() * 7.4 : 0,
                alpha: randomBetween(0.38, 0.92),
                color: Math.random() > 0.3 ? '255,255,255' : '196,218,239'
            };
        }

        return {
            x: Math.random() * width,
            y: initial ? Math.random() * height : randomBetween(-70, -12),
            size: randomBetween(1.1, 4.2),
            speed: randomBetween(0.12, 0.48),
            drift: randomBetween(7, 22),
            phase: Math.random() * Math.PI * 2,
            rotation: Math.random() * Math.PI * 2,
            spin: randomBetween(-0.018, 0.018),
            alpha: randomBetween(0.32, 0.82),
            color: Math.random() > 0.45 ? '255,182,193' : '255,105,180',
            glow: Math.random() < 0.24
        };
    }

    function resetParticle(particle, initial) {
        particle.x = Math.random() * width;
        particle.y = isGroom
            ? (initial ? Math.random() * height : height + randomBetween(12, 80))
            : (initial ? Math.random() * height : randomBetween(-70, -12));
        particle.age = initial ? Math.random() * 7.4 : 0;
        particle.heartAngle = Math.random() * Math.PI * 2;
        particle.alpha = randomBetween(0.38, 0.92);
    }

    function createButterflies() {
        butterflies = [];
        if (isGroom) {
            return;
        }

        var butterflyCount = width < 768 ? 2 : 4;
        for (var i = 0; i < butterflyCount; i++) {
            var centerX = width * randomBetween(0.25, 0.75);
            var centerY = height * randomBetween(0.5, 0.82);
            butterflies.push({
                centerX: centerX,
                centerY: centerY,
                orbitX: width * randomBetween(0.12, 0.24),
                orbitY: height * randomBetween(0.05, 0.13),
                phase: Math.random() * Math.PI * 2,
                speed: randomBetween(0.00022, 0.00042),
                x: centerX,
                y: centerY,
                angle: 0,
                trail: []
            });
        }
    }

    function resizeCanvas() {
        width = window.innerWidth;
        height = window.innerHeight;
        dpr = Math.min(window.devicePixelRatio || 1, width < 768 ? 1.5 : 2);

        canvas.width = Math.round(width * dpr);
        canvas.height = Math.round(height * dpr);
        canvas.style.width = '100vw';
        canvas.style.height = '100vh';
        context.setTransform(dpr, 0, 0, dpr, 0, 0);

        initialParticleTarget = particleCountForDevice();
        particles = [];
        for (var i = 0; i < initialParticleTarget; i++) {
            particles.push(createParticle(true));
        }
        createButterflies();

        if (reduceMotion) {
            drawStaticFrame();
        }
    }

    function drawGroomBackdrop(time) {
        var background = context.createLinearGradient(0, 0, 0, height);
        background.addColorStop(0, '#0a1321');
        background.addColorStop(0.52, '#101b2c');
        background.addColorStop(1, '#03070d');
        context.fillStyle = background;
        context.fillRect(0, 0, width, height);

        var centerGlow = context.createRadialGradient(
            width / 2,
            height * 0.4,
            0,
            width / 2,
            height * 0.4,
            Math.min(width, height) * 0.48
        );
        centerGlow.addColorStop(0, 'rgba(213, 232, 255, ' + (0.14 + Math.sin(time * 0.001) * 0.025) + ')');
        centerGlow.addColorStop(0.54, 'rgba(144, 176, 216, 0.035)');
        centerGlow.addColorStop(1, 'rgba(0, 0, 0, 0)');
        context.fillStyle = centerGlow;
        context.fillRect(0, 0, width, height);
    }

    function drawGroomWaves(time) {
        context.save();
        context.globalCompositeOperation = 'lighter';
        context.shadowBlur = 13;

        for (var line = 0; line < 3; line++) {
            context.beginPath();
            context.strokeStyle = 'rgba(' + (line === 1 ? '238,246,255' : '176,207,238') + ',' + (0.34 - line * 0.07) + ')';
            context.lineWidth = line === 0 ? 1.7 : 1;
            context.shadowColor = 'rgba(197,225,255,0.55)';

            for (var x = -10; x <= width + 10; x += 7) {
                var waveY = height - 54 - line * 15
                    + Math.sin(x * 0.012 + time * (0.0011 + line * 0.00018) + line * 1.4)
                    * (12 + line * 5);
                if (x === -10) {
                    context.moveTo(x, waveY);
                } else {
                    context.lineTo(x, waveY);
                }
            }
            context.stroke();
        }
        context.restore();
    }

    function drawGroomHeartAura(time) {
        var scale = Math.min(width, height) * 0.36;
        var centerX = width / 2;
        var centerY = height * 0.58;
        var pulse = 0.2 + Math.sin(time * 0.0012) * 0.045;

        context.save();
        context.beginPath();
        for (var step = 0; step <= 72; step++) {
            var angle = step / 72 * Math.PI * 2;
            var x = 16 * Math.pow(Math.sin(angle), 3);
            var y = 13 * Math.cos(angle)
                - 5 * Math.cos(2 * angle)
                - 2 * Math.cos(3 * angle)
                - Math.cos(4 * angle);
            var pointX = centerX + x / 17 * scale;
            var pointY = centerY - y / 17 * scale;
            if (step === 0) {
                context.moveTo(pointX, pointY);
            } else {
                context.lineTo(pointX, pointY);
            }
        }
        context.closePath();
        context.strokeStyle = 'rgba(211, 232, 255, ' + pulse + ')';
        context.lineWidth = 1.35;
        context.shadowBlur = 24;
        context.shadowColor = 'rgba(194, 222, 255, 0.62)';
        context.stroke();
        context.restore();
    }

    function updateAndDrawGroomParticles(delta, time) {
        context.save();
        context.globalCompositeOperation = 'lighter';
        context.shadowBlur = 9;
        context.shadowColor = 'rgba(205, 228, 255, 0.72)';

        for (var i = 0; i < particles.length; i++) {
            var particle = particles[i];
            particle.age += delta;

            if (particle.age < 2.2) {
                particle.y -= particle.speed * delta * 60;
                particle.x += Math.sin(time * 0.0012 + particle.phase) * particle.sway * delta * 60;
            } else {
                var target = heartPoint(particle);
                var pull = 1 - Math.exp(-delta * (particle.age < 5.2 ? 1.65 : 0.72));
                particle.x += (target.x - particle.x) * pull;
                particle.y += (target.y - particle.y) * pull;
                particle.x += Math.cos(time * 0.001 + particle.phase) * 0.13;
            }

            if (particle.age > 7.7) {
                resetParticle(particle, false);
            }

            var alpha = particle.alpha;
            if (particle.age > 6.8) {
                alpha *= Math.max(0, (7.7 - particle.age) / 0.9);
            }

            context.fillStyle = 'rgba(' + particle.color + ',' + alpha + ')';
            context.beginPath();
            context.arc(particle.x, particle.y, particle.size, 0, Math.PI * 2);
            context.fill();
        }
        context.restore();
    }

    function drawGroomFrame(delta, time, animate) {
        context.clearRect(0, 0, width, height);
        drawGroomBackdrop(time);
        drawGroomWaves(time);
        drawGroomHeartAura(time);
        if (animate) {
            updateAndDrawGroomParticles(delta, time);
        } else {
            context.save();
            context.globalCompositeOperation = 'lighter';
            context.fillStyle = 'rgba(236,246,255,0.52)';
            context.shadowBlur = 8;
            context.shadowColor = 'rgba(205,228,255,0.62)';
            for (var i = 0; i < particles.length; i++) {
                context.beginPath();
                context.arc(particles[i].x, particles[i].y, particles[i].size, 0, Math.PI * 2);
                context.fill();
            }
            context.restore();
        }
    }

    function drawBrideBackdrop(time) {
        var background = context.createLinearGradient(0, 0, 0, height);
        background.addColorStop(0, '#fff5f8');
        background.addColorStop(0.54, '#ffeaf0');
        background.addColorStop(1, '#f8dce6');
        context.fillStyle = background;
        context.fillRect(0, 0, width, height);

        var glowX = width * (0.52 + Math.sin(time * 0.00018) * 0.1);
        var glowY = height * (0.22 + Math.cos(time * 0.00014) * 0.05);
        var glow = context.createRadialGradient(
            glowX,
            glowY,
            0,
            glowX,
            glowY,
            Math.max(width, height) * 0.58
        );
        glow.addColorStop(0, 'rgba(255, 170, 196, 0.3)');
        glow.addColorStop(0.46, 'rgba(255, 188, 207, 0.12)');
        glow.addColorStop(1, 'rgba(255, 255, 255, 0)');
        context.fillStyle = glow;
        context.fillRect(0, 0, width, height);
    }

    function updateAndDrawBrideParticles(delta, time) {
        context.save();
        context.globalCompositeOperation = 'source-over';
        context.shadowBlur = 7;

        for (var i = 0; i < particles.length; i++) {
            var particle = particles[i];
            particle.y += particle.speed * delta * 60;
            particle.x += Math.sin(time * 0.00085 + particle.phase) * particle.drift * delta;
            particle.rotation += particle.spin * delta * 60;

            if (particle.y > height + 30 || particle.x < -30 || particle.x > width + 30) {
                resetParticle(particle, false);
            }

            context.save();
            context.translate(particle.x, particle.y);
            context.rotate(particle.rotation);
            context.fillStyle = 'rgba(' + particle.color + ',' + particle.alpha + ')';
            context.shadowColor = 'rgba(255, 105, 180, 0.44)';

            if (particle.glow) {
                context.beginPath();
                context.arc(0, 0, particle.size * 0.8, 0, Math.PI * 2);
                context.fill();
            } else {
                context.beginPath();
                context.ellipse(0, 0, particle.size * 1.35, particle.size * 0.62, 0, 0, Math.PI * 2);
                context.fill();
            }
            context.restore();
        }
        context.restore();
    }

    function drawButterflies(time) {
        context.save();

        for (var i = 0; i < butterflies.length; i++) {
            var butterfly = butterflies[i];
            var angle = time * butterfly.speed + butterfly.phase;
            var nextX = butterfly.centerX + Math.cos(angle) * butterfly.orbitX
                + Math.cos(angle * 2.7) * butterfly.orbitX * 0.12;
            var nextY = butterfly.centerY + Math.sin(angle * 1.65) * butterfly.orbitY
                + Math.sin(angle * 3.2) * butterfly.orbitY * 0.18;
            butterfly.angle = Math.atan2(nextY - butterfly.y, nextX - butterfly.x);
            butterfly.x = nextX;
            butterfly.y = nextY;
            butterfly.trail.push({ x: nextX, y: nextY });

            if (butterfly.trail.length > 14) {
                butterfly.trail.shift();
            }

            if (butterfly.trail.length > 1) {
                context.beginPath();
                context.moveTo(butterfly.trail[0].x, butterfly.trail[0].y);
                for (var trailIndex = 1; trailIndex < butterfly.trail.length; trailIndex++) {
                    context.lineTo(butterfly.trail[trailIndex].x, butterfly.trail[trailIndex].y);
                }
                context.strokeStyle = 'rgba(255, 105, 180, 0.18)';
                context.lineWidth = 1;
                context.stroke();
            }

            var flap = 0.32 + Math.abs(Math.sin(time * 0.008 + butterfly.phase)) * 0.78;
            context.save();
            context.translate(butterfly.x, butterfly.y);
            context.rotate(butterfly.angle);
            context.shadowBlur = 9;
            context.shadowColor = 'rgba(255, 105, 180, 0.36)';
            context.fillStyle = 'rgba(255, 150, 190, 0.5)';
            context.strokeStyle = 'rgba(255, 255, 255, 0.7)';
            context.lineWidth = 0.8;

            for (var side = -1; side <= 1; side += 2) {
                context.beginPath();
                context.moveTo(0, 0);
                context.bezierCurveTo(
                    side * (8 + flap * 8), -16,
                    side * (31 + flap * 13), -11,
                    0, 2
                );
                context.bezierCurveTo(
                    side * (22 + flap * 8), 12,
                    side * (9 + flap * 5), 9,
                    0, 0
                );
                context.fill();
                context.stroke();
            }

            context.strokeStyle = 'rgba(122, 65, 89, 0.6)';
            context.lineWidth = 1.4;
            context.beginPath();
            context.moveTo(0, -4);
            context.lineTo(0, 6);
            context.stroke();
            context.restore();
        }
        context.restore();
    }

    function drawBrideFrame(delta, time, animate) {
        context.clearRect(0, 0, width, height);
        drawBrideBackdrop(time);
        if (animate) {
            updateAndDrawBrideParticles(delta, time);
            drawButterflies(time);
        } else {
            context.save();
            context.fillStyle = 'rgba(255,182,193,0.52)';
            for (var i = 0; i < particles.length; i++) {
                context.beginPath();
                context.ellipse(
                    particles[i].x,
                    particles[i].y,
                    particles[i].size * 1.25,
                    particles[i].size * 0.58,
                    particles[i].rotation,
                    0,
                    Math.PI * 2
                );
                context.fill();
            }
            context.restore();
        }
    }

    function drawStaticFrame() {
        if (isGroom) {
            drawGroomFrame(0, 900, false);
        } else {
            drawBrideFrame(0, 900, false);
        }
    }

    function renderFrame(now) {
        if (!running) {
            return;
        }

        var delta = lastFrameTime === 0 ? 1 / 60 : Math.min((now - lastFrameTime) / 1000, 0.05);
        lastFrameTime = now;

        if (isGroom) {
            drawGroomFrame(delta, now, true);
        } else {
            drawBrideFrame(delta, now, true);
        }

        sampledFrames++;
        if (sampleStartedAt === 0) {
            sampleStartedAt = now;
        } else if (now - sampleStartedAt > 2000) {
            var fps = sampledFrames * 1000 / (now - sampleStartedAt);
            if (fps < 42 && particles.length > 24) {
                particles.splice(-Math.max(1, Math.ceil(particles.length * 0.2)));
            }
            sampledFrames = 0;
            sampleStartedAt = now;
        }

        animationFrameId = window.requestAnimationFrame(renderFrame);
    }

    function startAnimation() {
        if (running || reduceMotion) {
            return;
        }
        running = true;
        lastFrameTime = 0;
        sampleStartedAt = 0;
        sampledFrames = 0;
        animationFrameId = window.requestAnimationFrame(renderFrame);
    }

    function stopAnimation() {
        running = false;
        window.cancelAnimationFrame(animationFrameId);
    }

    var resizeTimer = 0;
    window.addEventListener('resize', function () {
        window.clearTimeout(resizeTimer);
        resizeTimer = window.setTimeout(function () {
            resizeCanvas();
            if (!reduceMotion) {
                stopAnimation();
                startAnimation();
            }
        }, 160);
    });

    document.addEventListener('visibilitychange', function () {
        if (document.hidden) {
            stopAnimation();
        } else {
            startAnimation();
        }
    });

    resizeCanvas();
    if (!reduceMotion) {
        startAnimation();
    }
}

function initSidebarNavigation() {
    var navItems = document.querySelectorAll('.nav-item');
    var views = document.querySelectorAll('.admin-page');

    for (var i = 0; i < navItems.length; i++) {
        navItems[i].addEventListener('click', function () {
            var targetView = this.getAttribute('data-view');
            if (!targetView) {
                return;
            }

            for (var j = 0; j < navItems.length; j++) {
                navItems[j].classList.toggle('is-active', navItems[j] === this);
            }
            for (var k = 0; k < views.length; k++) {
                views[k].hidden = views[k].id !== 'view-' + targetView;
            }

            var titles = {
                tasks: '任务管理',
                games: '游戏中心',
                gifts: '礼金账本'
            };
            var title = titles[targetView] || '任务管理';
            setText('page-title', title);
            setText('breadcrumb-current', title);
            document.title = '囍事帮管理系统 - ' + title;
            closeSidebar();
        });
    }
}

function initSidebarToggle() {
    var toggle = document.getElementById('sidebar-toggle');
    var overlay = document.getElementById('sidebar-overlay');
    var sidebar = document.getElementById('admin-sidebar');

    toggle.addEventListener('click', function () {
        var open = sidebar.classList.toggle('is-open');
        overlay.classList.toggle('is-visible', open);
    });

    overlay.addEventListener('click', closeSidebar);
}

function closeSidebar() {
    var sidebar = document.getElementById('admin-sidebar');
    var overlay = document.getElementById('sidebar-overlay');
    sidebar.classList.remove('is-open');
    overlay.classList.remove('is-visible');
}

function initTaskPage(role, userName) {
    var taskState = document.getElementById('task-state');
    var taskList = document.getElementById('admin-task-list');
    var filterButtons = document.querySelectorAll('.filter-btn');
    var deadlineBanner = document.getElementById('deadline-banner');
    var deadlineText = document.getElementById('deadline-text');
    var allTasks = [];
    var currentFilter = 'ALL';
    var canComplete = role === 'SIBLING' || role === 'HOST';
    var urgentTask = null;

    setText('personal-task-description', '只显示分配给“' + userName + '”的任务和进度。');

    function normalizeStatus(status) {
        return (status || 'TODO').toUpperCase();
    }

    function updateStats(tasks) {
        var doneCount = tasks.filter(function (task) {
            return normalizeStatus(task.status) === 'DONE';
        }).length;
        setText('task-total', tasks.length);
        setText('task-pending', tasks.length - doneCount);
        setText('task-done', doneCount);
    }

    function filteredTasks() {
        if (currentFilter === 'DONE') {
            return allTasks.filter(function (task) {
                return normalizeStatus(task.status) === 'DONE';
            });
        }
        if (currentFilter === 'TODO') {
            return allTasks.filter(function (task) {
                return normalizeStatus(task.status) !== 'DONE';
            });
        }
        return allTasks;
    }

    function renderTasks() {
        taskList.replaceChildren();
        var tasks = filteredTasks().slice().sort(function (left, right) {
            return (right.id || 0) - (left.id || 0);
        });

        if (tasks.length === 0) {
            taskState.hidden = false;
            taskState.textContent = currentFilter === 'DONE'
                ? '还没有已完成的任务。'
                : '当前没有符合条件的任务。';
            return;
        }

        taskState.hidden = true;
        tasks.forEach(function (task) {
            taskList.appendChild(createTaskCard(task, canComplete));
        });
    }

    function updateDeadlineBanner() {
        if (!urgentTask || !urgentTask.dueTime) {
            deadlineBanner.hidden = true;
            return;
        }

        var dueAt = new Date(urgentTask.dueTime).getTime();
        if (Number.isNaN(dueAt)) {
            deadlineBanner.hidden = true;
            return;
        }

        var remaining = dueAt - Date.now();
        deadlineBanner.hidden = false;
        if (remaining <= 0) {
            deadlineText.textContent = '您的【' + (urgentTask.title || '未命名任务') + '】任务已超时，请抓紧处理！';
            return;
        }
        deadlineText.textContent =
            '您的【' + (urgentTask.title || '未命名任务') + '】任务仅剩 ' +
            formatCountdown(remaining) + '，请抓紧！';
    }

    function selectUrgentTask(tasks) {
        var now = Date.now();
        var next24Hours = now + 24 * 60 * 60 * 1000;
        return tasks
            .filter(function (task) {
                if (normalizeStatus(task.status) !== 'TODO' || !task.dueTime) {
                    return false;
                }
                var dueAt = new Date(task.dueTime).getTime();
                return !Number.isNaN(dueAt) && dueAt < next24Hours;
            })
            .sort(function (left, right) {
                return new Date(left.dueTime).getTime() - new Date(right.dueTime).getTime();
            })[0] || null;
    }

    function createTaskCard(task, allowComplete) {
        var normalizedStatus = normalizeStatus(task.status);
        var card = document.createElement('article');
        card.className = 'mobile-task-card';
        if (normalizedStatus === 'DONE') {
            card.classList.add('is-completed');
        }

        var title = document.createElement('h4');
        title.className = 'mobile-task-title';
        title.textContent = task.title || '未命名任务';

        var owner = document.createElement('div');
        owner.className = 'mobile-task-owner';
        var ownerIcon = document.createElement('span');
        ownerIcon.className = 'mobile-task-owner-icon';
        ownerIcon.textContent = '👤';
        ownerIcon.setAttribute('aria-hidden', 'true');
        var ownerName = document.createElement('span');
        ownerName.textContent = '负责人 · ' + (task.ownerName || '未指定');
        owner.appendChild(ownerIcon);
        owner.appendChild(ownerName);

        var footer = document.createElement('div');
        footer.className = 'mobile-task-footer';

        var status = document.createElement('span');
        status.className = 'task-card-status is-' + normalizedStatus.toLowerCase();
        status.textContent = statusLabel(task.status);
        footer.appendChild(status);

        if (task.dueTime) {
            var countdown = document.createElement('span');
            countdown.className = 'mobile-task-countdown';
            countdown.dataset.dueTime = task.dueTime;
            countdown.title = '截止时间：' + formatDate(task.dueTime);
            countdown.textContent = cardCountdownText(task.dueTime);
            footer.appendChild(countdown);
        }

        card.appendChild(title);
        card.appendChild(owner);
        card.appendChild(footer);

        if (allowComplete && normalizedStatus !== 'DONE') {
            var completeButton = document.createElement('button');
            completeButton.className = 'mobile-task-complete-btn';
            completeButton.type = 'button';
            completeButton.textContent = '标记完成';
            completeButton.addEventListener('click', function () {
                completeTask(task, completeButton);
            });
            card.appendChild(completeButton);
        }

        return card;
    }

    function updateCardCountdowns() {
        var countdowns = taskList.querySelectorAll('[data-due-time]');
        for (var i = 0; i < countdowns.length; i++) {
            countdowns[i].textContent = cardCountdownText(countdowns[i].dataset.dueTime);
        }
    }

    function cardCountdownText(dueTime) {
        var dueAt = new Date(dueTime).getTime();
        if (Number.isNaN(dueAt)) {
            return '';
        }
        var remaining = dueAt - Date.now();
        if (remaining <= 0) {
            return '已超时';
        }
        return '剩余 ' + formatCountdown(remaining);
    }

    async function completeTask(task, button) {
        button.disabled = true;
        button.textContent = '处理中...';

        try {
            await requestJson('/api/tasks/' + task.id + '/status', {
                method: 'PATCH',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({ status: 'DONE' })
            });
            await loadTasks();
        } catch (error) {
            button.disabled = false;
            button.textContent = '重试完成';
            taskState.hidden = false;
            taskState.textContent = '任务状态更新失败，请重试。';
        }
    }

    async function loadTasks() {
        taskState.hidden = false;
        taskState.textContent = '正在加载任务...';
        taskList.replaceChildren();

        try {
            allTasks = await requestJson('/api/tasks', {
                headers: { 'Accept': 'application/json' }
            });
            updateStats(allTasks);
            urgentTask = selectUrgentTask(allTasks);
            updateDeadlineBanner();
            renderTasks();
        } catch (error) {
            taskState.textContent = '任务加载失败，请稍后刷新重试。';
            deadlineBanner.hidden = true;
        }
    }

    for (var i = 0; i < filterButtons.length; i++) {
        filterButtons[i].addEventListener('click', function () {
            currentFilter = this.getAttribute('data-filter');
            for (var j = 0; j < filterButtons.length; j++) {
                filterButtons[j].classList.toggle('is-active', filterButtons[j] === this);
            }
            renderTasks();
        });
    }

    document.getElementById('refresh-tasks').addEventListener('click', loadTasks);
    window.setInterval(function () {
        updateDeadlineBanner();
        updateCardCountdowns();
    }, 1000);
    loadTasks();
}

function initGiftLedger() {
    var form = document.getElementById('gift-form');
    var submitButton = document.getElementById('gift-submit');
    var formMessage = document.getElementById('gift-form-message');
    var giftState = document.getElementById('gift-state');
    var giftList = document.getElementById('gift-record-list');

    function giftHeaders(includeJson) {
        var headers = {
            'Accept': 'application/json'
        };
        if (includeJson) {
            headers['Content-Type'] = 'application/json';
        }
        return headers;
    }

    async function loadGifts() {
        giftState.hidden = false;
        giftState.textContent = '正在加载礼金记录...';
        giftList.replaceChildren();

        try {
            var response = await authenticatedFetch('/api/gifts', {
                headers: giftHeaders(false)
            });
            var result = await parseApiResponse(response);
            if (!result.ok) {
                throw new Error(result.message);
            }

            var gifts = result.data || [];
            renderGifts(gifts);
        } catch (error) {
            showToast(error.message || '礼金记录加载失败，请稍后重试。');
            giftState.textContent = error.message || '礼金记录加载失败，请稍后重试。';
        }
    }

    function renderGifts(gifts) {
        var total = gifts.reduce(function (sum, gift) {
            return sum + Number(gift.amount || 0);
        }, 0);

        setText('gift-total', formatCurrency(total));
        setText('gift-count', gifts.length);
        giftList.replaceChildren();

        if (gifts.length === 0) {
            giftState.hidden = false;
            giftState.textContent = '还没有礼金记录，请登记第一笔礼金。';
            return;
        }

        giftState.hidden = true;
        gifts.forEach(function (gift) {
            var row = document.createElement('article');
            row.className = 'gift-record';

            var identity = document.createElement('div');
            identity.className = 'gift-record-identity';
            var avatar = document.createElement('span');
            avatar.className = 'gift-record-avatar';
            avatar.textContent = '🧧';
            var copy = document.createElement('div');
            var name = document.createElement('strong');
            name.textContent = gift.guestName || '未填写姓名';
            var relation = document.createElement('span');
            relation.textContent = (gift.relation || '关系未备注') + ' · ' + formatDate(gift.createdAt);
            copy.appendChild(name);
            copy.appendChild(relation);
            identity.appendChild(avatar);
            identity.appendChild(copy);

            var amount = document.createElement('strong');
            amount.className = 'gift-record-amount';
            amount.textContent = formatCurrency(Number(gift.amount || 0));

            row.appendChild(identity);
            row.appendChild(amount);
            giftList.appendChild(row);
        });
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        formMessage.textContent = '';

        var guestName = document.getElementById('gift-guest-name').value.trim();
        var amount = Number(document.getElementById('gift-amount').value);
        var relation = document.getElementById('gift-relation').value.trim();

        if (!guestName) {
            formMessage.textContent = '请填写宾客姓名。';
            return;
        }
        if (!Number.isFinite(amount) || amount <= 0) {
            formMessage.textContent = '请输入正确的礼金金额。';
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = '正在保存...';

        try {
            var response = await authenticatedFetch('/api/gifts', {
                method: 'POST',
                headers: giftHeaders(true),
                body: JSON.stringify({
                    guestName: guestName,
                    amount: amount,
                    relation: relation
                })
            });
            var result = await parseApiResponse(response);
            if (!result.ok) {
                throw new Error(result.message);
            }

            form.reset();
            formMessage.textContent = '礼金已登记成功。';
            await loadGifts();
        } catch (error) {
            showToast(error.message || '保存失败，请稍后重试。');
            formMessage.textContent = error.message || '保存失败，请稍后重试。';
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = '确认记账';
        }
    });

    document.getElementById('refresh-gifts').addEventListener('click', loadGifts);
    loadGifts();
}

async function requestJson(url, options) {
    var response = await authenticatedFetch(url, options);
    var result = await parseApiResponse(response);
    if (!result.ok) {
        showToast(result.message);
        throw new Error(result.message);
    }
    return result.data;
}

async function authenticatedFetch(url, options) {
    var token = localStorage.getItem('authToken');
    if (!token) {
        window.location.replace('/');
        throw new Error('未登录');
    }

    var requestOptions = options || {};
    var headers = new Headers(requestOptions.headers || {});
    headers.set('Authorization', 'Bearer ' + token);
    requestOptions.headers = headers;

    var response = await fetch(url, requestOptions);
    if (response.status === 401) {
        showToast('登录已过期，请重新登录');
        localStorage.removeItem('authToken');
        window.setTimeout(function () {
            window.location.replace('/');
        }, 700);
        throw new Error('登录已过期');
    }
    return response;
}

function normalizeStatus(status) {
    return (status || 'TODO').toUpperCase();
}

function statusLabel(status) {
    var labels = {
        TODO: '待处理',
        DOING: '进行中',
        DONE: '已完成'
    };
    var normalized = normalizeStatus(status);
    return labels[normalized] || normalized;
}

function formatDate(value) {
    if (!value) {
        return '时间未知';
    }
    var date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return '时间未知';
    }
    return date.toLocaleString('zh-CN', {
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

function formatCountdown(milliseconds) {
    var totalSeconds = Math.max(0, Math.floor(milliseconds / 1000));
    var hours = Math.floor(totalSeconds / 3600);
    var minutes = Math.floor((totalSeconds % 3600) / 60);
    var seconds = totalSeconds % 60;
    return [
        String(hours).padStart(2, '0'),
        String(minutes).padStart(2, '0'),
        String(seconds).padStart(2, '0')
    ].join(':').replace(/^(\d+):(\d+):(\d+)$/, '$1小时$2分$3秒');
}

function formatCurrency(value) {
    return new Intl.NumberFormat('zh-CN', {
        style: 'currency',
        currency: 'CNY',
        minimumFractionDigits: 2
    }).format(value);
}

function initAiAssistant(role) {
    var fab = document.getElementById('ai-fab');
    var drawer = document.getElementById('ai-drawer');
    var backdrop = document.getElementById('ai-backdrop');
    var closeButton = document.getElementById('drawer-close');
    var messages = document.getElementById('chat-messages');
    var input = document.getElementById('message-input');
    var sendBtn = document.getElementById('send-btn');
    var sending = false;

    function setDrawerOpen(open) {
        drawer.classList.toggle('is-open', open);
        fab.classList.toggle('is-open', open);
        backdrop.classList.toggle('is-visible', open);
        drawer.setAttribute('aria-hidden', open ? 'false' : 'true');
        fab.setAttribute('aria-expanded', open ? 'true' : 'false');
        fab.setAttribute('aria-label', open ? '关闭智能助手' : '打开智能助手');
        if (open) {
            window.setTimeout(function () {
                input.focus();
            }, 220);
        }
    }

    function scrollToBottom() {
        messages.scrollTop = messages.scrollHeight;
    }

    function addBubble(text, who) {
        var row = document.createElement('div');
        row.className = 'msg ' + (who === 'user' ? 'msg-user' : 'msg-ai');
        var bubble = document.createElement('div');
        bubble.className = 'bubble';
        bubble.textContent = text;
        row.appendChild(bubble);
        messages.appendChild(row);
        scrollToBottom();
        return bubble;
    }

    function setSending(value) {
        sending = value;
        sendBtn.disabled = value;
        input.disabled = value;
    }

    async function send() {
        var message = input.value.trim();
        if (!message || sending) {
            return;
        }

        addBubble(message, 'user');
        input.value = '';
        setSending(true);

        var aiBubble = addBubble('正在思考...', 'ai');
        aiBubble.classList.add('bubble-thinking');
        var hasReceivedText = false;

        function appendText(text) {
            if (!text) {
                return;
            }
            if (!hasReceivedText) {
                hasReceivedText = true;
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '';
            }
            aiBubble.textContent += text;
            scrollToBottom();
        }

        var url = '/api/ai/agent/stream?message=' + encodeURIComponent(message);

        try {
            var response = await authenticatedFetch(url, {
                method: 'GET',
                headers: {
                    'Accept': 'text/event-stream'
                },
                cache: 'no-store'
            });

            if (!response.ok) {
                var errorResult = await parseApiResponse(response);
                throw new Error(errorResult.message);
            }
            if (!response.body) {
                throw new Error('当前浏览器不支持流式响应');
            }

            var reader = response.body.getReader();
            var decoder = new TextDecoder('utf-8');
            var buffer = '';

            function handleEvent(eventText) {
                var lines = eventText.split(/\r?\n/);
                var dataLines = [];
                for (var i = 0; i < lines.length; i++) {
                    if (lines[i].indexOf('data:') === 0) {
                        dataLines.push(lines[i].slice(5).replace(/^ /, ''));
                    }
                }
                if (dataLines.length > 0) {
                    appendText(dataLines.join('\n'));
                }
            }

            function consumeEvents(flush) {
                while (true) {
                    var boundary = buffer.match(/\r?\n\r?\n/);
                    if (!boundary) {
                        break;
                    }
                    var eventText = buffer.slice(0, boundary.index);
                    buffer = buffer.slice(boundary.index + boundary[0].length);
                    handleEvent(eventText);
                }
                if (flush && buffer.trim()) {
                    handleEvent(buffer);
                    buffer = '';
                }
            }

            try {
                while (true) {
                    var result = await reader.read();
                    if (result.done) {
                        break;
                    }
                    buffer += decoder.decode(result.value, { stream: true });
                    consumeEvents(false);
                }

                buffer += decoder.decode();
                consumeEvents(true);
            } finally {
                reader.releaseLock();
            }

            if (!hasReceivedText) {
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '暂时没有收到回复，请稍后再试。';
            }
        } catch (error) {
            showToast(error.message || '网络出错了，请稍后再试。');
            if (hasReceivedText) {
                aiBubble.textContent += '\n\n（连接中断，请稍后再试。）';
            } else {
                aiBubble.classList.remove('bubble-thinking');
                aiBubble.textContent = '网络出错了，请稍后再试。';
            }
            scrollToBottom();
        } finally {
            setSending(false);
            input.focus();
        }
    }

    fab.addEventListener('click', function () {
        setDrawerOpen(!drawer.classList.contains('is-open'));
    });
    closeButton.addEventListener('click', function () {
        setDrawerOpen(false);
    });
    backdrop.addEventListener('click', function () {
        setDrawerOpen(false);
    });
    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') {
            setDrawerOpen(false);
            closeSidebar();
        }
    });

    sendBtn.addEventListener('click', send);
    input.addEventListener('keydown', function (event) {
        if (event.key === 'Enter' && !event.isComposing) {
            send();
        }
    });
}

function initGameDirector() {
    var cards = document.querySelectorAll('.game-card[data-game]');
    var modal = document.getElementById('game-detail-modal');
    if (cards.length === 0 || !modal) {
        return;
    }

    var closeButton = document.getElementById('game-detail-close');
    var title = document.getElementById('game-detail-title');
    var emoji = document.getElementById('game-detail-emoji');
    var props = document.getElementById('game-detail-props');
    var rules = document.getElementById('game-detail-rules');
    var styleSelect = document.getElementById('host-style');
    var storyInput = document.getElementById('host-story');
    var generateButton = document.getElementById('generate-host-script');
    var speakButton = document.getElementById('speak-host-script');
    var resultTitle = document.getElementById('game-result-title');
    var resultStatus = document.getElementById('game-result-status');
    var resultText = document.getElementById('game-result-text');
    var activeGame = null;
    var generating = false;
    var speaking = false;

    function stopSpeech() {
        if (window.speechSynthesis) {
            window.speechSynthesis.cancel();
        }
        speaking = false;
        speakButton.textContent = '🔊 语音播报';
    }

    function openGame(card) {
        activeGame = {
            name: card.getAttribute('data-game'),
            props: card.getAttribute('data-props') || '暂无说明',
            rules: card.getAttribute('data-rules') || '暂无规则'
        };
        title.textContent = activeGame.name;
        emoji.textContent = card.querySelector('.game-emoji')
            ? card.querySelector('.game-emoji').textContent
            : '🎮';
        props.textContent = activeGame.props;
        rules.textContent = activeGame.rules;
        storyInput.value = '';
        resultTitle.textContent = '游戏规则';
        resultStatus.textContent = '可直接语音播报';
        resultText.textContent = activeGame.rules;
        stopSpeech();
        modal.showModal();
    }

    function closeGame() {
        stopSpeech();
        modal.close();
    }

    function parseSseEvent(eventText) {
        var lines = eventText.split(/\r?\n/);
        var dataLines = [];
        for (var i = 0; i < lines.length; i++) {
            if (lines[i].indexOf('data:') === 0) {
                dataLines.push(lines[i].slice(5).replace(/^ /, ''));
            }
        }
        return dataLines.length ? dataLines.join('\n') : '';
    }

    async function generateHostScript() {
        if (!activeGame || generating) {
            return;
        }

        stopSpeech();
        generating = true;
        generateButton.disabled = true;
        speakButton.disabled = true;
        generateButton.textContent = '✨ 正在撰写...';
        resultTitle.textContent = 'AI 主持词';
        resultStatus.textContent = '正在捕捉婚礼画面...';
        resultText.textContent = '';
        var received = false;

        try {
            var response = await authenticatedFetch('/api/ai/host-script', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'text/event-stream'
                },
                body: JSON.stringify({
                    gameName: activeGame.name,
                    style: styleSelect.value,
                    story: storyInput.value.trim(),
                    rules: activeGame.rules
                })
            });

            if (!response.ok) {
                var errorResult = await parseApiResponse(response);
                throw new Error(errorResult.message);
            }
            if (!response.body) {
                throw new Error('当前浏览器不支持流式生成');
            }

            var reader = response.body.getReader();
            var decoder = new TextDecoder('utf-8');
            var buffer = '';

            function handleEvent(eventText) {
                var text = parseSseEvent(eventText);
                if (!text) {
                    return;
                }
                received = true;
                resultText.textContent += text;
                resultText.scrollTop = resultText.scrollHeight;
            }

            function consumeEvents(flush) {
                while (true) {
                    var boundary = buffer.match(/\r?\n\r?\n/);
                    if (!boundary) {
                        break;
                    }
                    var eventText = buffer.slice(0, boundary.index);
                    buffer = buffer.slice(boundary.index + boundary[0].length);
                    handleEvent(eventText);
                }
                if (flush && buffer.trim()) {
                    handleEvent(buffer);
                    buffer = '';
                }
            }

            try {
                while (true) {
                    var result = await reader.read();
                    if (result.done) {
                        break;
                    }
                    buffer += decoder.decode(result.value, { stream: true });
                    consumeEvents(false);
                }
                buffer += decoder.decode();
                consumeEvents(true);
            } finally {
                reader.releaseLock();
            }

            if (!received) {
                resultText.textContent = 'AI 暂时没有生成主持词，请稍后重试。';
                resultStatus.textContent = '生成未完成';
            } else {
                resultStatus.textContent = '主持词已生成，可以播报';
            }
        } catch (error) {
            resultStatus.textContent = '生成失败';
            if (!resultText.textContent) {
                resultText.textContent = error.message || '生成失败，请稍后重试。';
            }
            showToast(error.message || 'AI 主持词生成失败');
        } finally {
            generating = false;
            generateButton.disabled = false;
            speakButton.disabled = false;
            generateButton.textContent = '✨ AI 生成主持词';
        }
    }

    function speakResult() {
        var text = resultText.textContent.trim();
        if (!text) {
            showToast('请先生成主持词或选择游戏规则');
            return;
        }
        if (!('speechSynthesis' in window) || !('SpeechSynthesisUtterance' in window)) {
            showToast('当前浏览器不支持语音播报');
            return;
        }

        if (speaking) {
            stopSpeech();
            return;
        }

        window.speechSynthesis.cancel();
        var utterance = new SpeechSynthesisUtterance(text);
        utterance.lang = 'zh-CN';
        utterance.rate = 0.94;
        utterance.pitch = 1.05;
        var voices = window.speechSynthesis.getVoices();
        for (var i = 0; i < voices.length; i++) {
            if (voices[i].lang && voices[i].lang.toLowerCase().indexOf('zh') === 0) {
                utterance.voice = voices[i];
                break;
            }
        }

        utterance.onstart = function () {
            speaking = true;
            speakButton.textContent = '🔊 正在播报...';
        };
        utterance.onend = function () {
            speaking = false;
            speakButton.textContent = '🔊 语音播报';
        };
        utterance.onerror = function () {
            speaking = false;
            speakButton.textContent = '🔊 语音播报';
            showToast('语音播报失败，请检查浏览器语音权限');
        };
        window.speechSynthesis.speak(utterance);
    }

    for (var i = 0; i < cards.length; i++) {
        cards[i].addEventListener('click', function () {
            openGame(this);
        });
        cards[i].addEventListener('keydown', function (event) {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                openGame(this);
            }
        });
    }

    closeButton.addEventListener('click', closeGame);
    modal.addEventListener('click', function (event) {
        if (event.target === modal) {
            closeGame();
        }
    });
    modal.addEventListener('cancel', stopSpeech);
    generateButton.addEventListener('click', generateHostScript);
    speakButton.addEventListener('click', speakResult);
}
