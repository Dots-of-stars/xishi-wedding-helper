<script setup lang="ts">
import {
    computed,
    onBeforeUnmount,
    onMounted,
    ref,
    watch
} from 'vue';
import { useUiStore } from '../../stores/ui';

interface Particle {
    x: number;
    y: number;
    size: number;
    speed: number;
    phase: number;
    drift: number;
    rotation: number;
    spin: number;
    alpha: number;
    color: string;
    glow: boolean;
    age: number;
    heartAngle: number;
}

interface Butterfly {
    centerX: number;
    centerY: number;
    orbitX: number;
    orbitY: number;
    phase: number;
    speed: number;
    x: number;
    y: number;
    angle: number;
    trail: Array<{ x: number; y: number }>;
}

const props = defineProps<{
    role: string;
}>();

const ui = useUiStore();
const canvas = ref<HTMLCanvasElement | null>(null);
const reducedMotion = ref(
    window.matchMedia
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches
);
const active = computed(() => (
    (props.role === 'GROOM' || props.role === 'BRIDE')
    && !ui.elderMode
));
const isGroom = computed(() => props.role === 'GROOM');

let context: CanvasRenderingContext2D | null = null;
let width = 0;
let height = 0;
let particles: Particle[] = [];
let butterflies: Butterfly[] = [];
let frameId = 0;
let lastFrameTime = 0;
let running = false;
let resizeTimer = 0;
let sampleStart = 0;
let sampledFrames = 0;
let motionQuery: MediaQueryList | null = null;

function randomBetween(min: number, max: number): number {
    return min + Math.random() * (max - min);
}

function particleTarget(): number {
    const mobile = width < 768;
    const cores = navigator.hardwareConcurrency || 4;
    const memory = (navigator as Navigator & { deviceMemory?: number }).deviceMemory || 8;
    let count = mobile ? 42 : 68;
    if (cores <= 4) {
        count *= 0.82;
    }
    if (memory <= 4) {
        count *= 0.8;
    }
    return Math.max(22, Math.min(90, Math.round(count)));
}

function createParticle(initial = false): Particle {
    return {
        x: Math.random() * width,
        y: isGroom.value
            ? (initial ? Math.random() * height : height + randomBetween(12, 70))
            : (initial ? Math.random() * height : randomBetween(-70, -12)),
        size: isGroom.value ? randomBetween(0.8, 2.2) : randomBetween(1.2, 4),
        speed: randomBetween(0.16, 0.55),
        drift: randomBetween(7, 19),
        phase: Math.random() * Math.PI * 2,
        rotation: Math.random() * Math.PI * 2,
        spin: randomBetween(-0.018, 0.018),
        alpha: randomBetween(0.34, 0.84),
        color: isGroom.value
            ? (Math.random() > 0.35 ? '255,255,255' : '185,213,243')
            : (Math.random() > 0.45 ? '255,182,193' : '255,105,180'),
        glow: !isGroom.value && Math.random() < 0.24,
        age: initial ? Math.random() * 7.2 : 0,
        heartAngle: Math.random() * Math.PI * 2
    };
}

function resetParticle(particle: Particle): void {
    particle.x = Math.random() * width;
    particle.y = isGroom.value ? height + 30 : -30;
    particle.age = 0;
    particle.heartAngle = Math.random() * Math.PI * 2;
    particle.alpha = randomBetween(0.34, 0.84);
}

function createButterflies(): void {
    butterflies = [];
    if (isGroom.value) {
        return;
    }
    const count = width < 768 ? 2 : 3;
    for (let index = 0; index < count; index += 1) {
        const centerX = width * randomBetween(0.24, 0.76);
        const centerY = height * randomBetween(0.5, 0.8);
        butterflies.push({
            centerX,
            centerY,
            orbitX: width * randomBetween(0.1, 0.22),
            orbitY: height * randomBetween(0.05, 0.12),
            phase: Math.random() * Math.PI * 2,
            speed: randomBetween(0.00022, 0.00042),
            x: centerX,
            y: centerY,
            angle: 0,
            trail: []
        });
    }
}

function resize(): void {
    if (!canvas.value || !context) {
        return;
    }
    width = window.innerWidth;
    height = window.innerHeight;
    const dpr = Math.min(window.devicePixelRatio || 1, 1.5);
    canvas.value.width = Math.round(width * dpr);
    canvas.value.height = Math.round(height * dpr);
    canvas.value.style.width = '100vw';
    canvas.value.style.height = '100vh';
    context.setTransform(dpr, 0, 0, dpr, 0, 0);
    particles = Array.from({ length: particleTarget() }, () => createParticle(true));
    createButterflies();
    if (reducedMotion.value) {
        drawStaticFrame();
    }
}

function heartPoint(particle: Particle): { x: number; y: number } {
    const scale = Math.min(width, height) * 0.34;
    const angle = particle.heartAngle;
    const x = 16 * Math.sin(angle) ** 3;
    const y = 13 * Math.cos(angle)
        - 5 * Math.cos(2 * angle)
        - 2 * Math.cos(3 * angle)
        - Math.cos(4 * angle);
    return {
        x: width / 2 + (x / 17) * scale,
        y: height * 0.57 - (y / 17) * scale
    };
}

function drawGroomBackdrop(time: number): void {
    if (!context) {
        return;
    }
    const gradient = context.createLinearGradient(0, 0, 0, height);
    gradient.addColorStop(0, '#091321');
    gradient.addColorStop(0.55, '#101d2e');
    gradient.addColorStop(1, '#03070d');
    context.fillStyle = gradient;
    context.fillRect(0, 0, width, height);

    const glow = context.createRadialGradient(
        width / 2,
        height * 0.4,
        0,
        width / 2,
        height * 0.4,
        Math.min(width, height) * 0.48
    );
    glow.addColorStop(0, `rgba(215,234,255,${0.13 + Math.sin(time * 0.001) * 0.02})`);
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    context.fillStyle = glow;
    context.fillRect(0, 0, width, height);
}

function drawHeartAura(time: number): void {
    if (!context) {
        return;
    }
    const scale = Math.min(width, height) * 0.34;
    context.save();
    context.beginPath();
    for (let step = 0; step <= 72; step += 1) {
        const angle = step / 72 * Math.PI * 2;
        const x = 16 * Math.sin(angle) ** 3;
        const y = 13 * Math.cos(angle)
            - 5 * Math.cos(2 * angle)
            - 2 * Math.cos(3 * angle)
            - Math.cos(4 * angle);
        const pointX = width / 2 + (x / 17) * scale;
        const pointY = height * 0.57 - (y / 17) * scale;
        if (step === 0) {
            context.moveTo(pointX, pointY);
        } else {
            context.lineTo(pointX, pointY);
        }
    }
    context.closePath();
    context.strokeStyle = `rgba(211,232,255,${0.18 + Math.sin(time * 0.0012) * 0.035})`;
    context.lineWidth = 1.2;
    context.shadowBlur = 10;
    context.shadowColor = 'rgba(194,222,255,0.5)';
    context.stroke();
    context.restore();
}

function drawWaves(time: number): void {
    if (!context) {
        return;
    }
    context.save();
    context.globalCompositeOperation = 'lighter';
    context.shadowBlur = 7;
    for (let line = 0; line < 3; line += 1) {
        context.beginPath();
        context.strokeStyle = `rgba(${line === 1 ? '238,246,255' : '176,207,238'},${0.3 - line * 0.06})`;
        context.lineWidth = line === 0 ? 1.5 : 0.9;
        context.shadowColor = 'rgba(197,225,255,0.42)';
        for (let x = -10; x <= width + 10; x += 10) {
            const y = height - 48 - line * 14
                + Math.sin(x * 0.012 + time * (0.001 + line * 0.00016) + line)
                * (11 + line * 4);
            if (x === -10) {
                context.moveTo(x, y);
            } else {
                context.lineTo(x, y);
            }
        }
        context.stroke();
    }
    context.restore();
}

function drawGroomParticles(delta: number, time: number, animate: boolean): void {
    if (!context) {
        return;
    }
    context.save();
    context.globalCompositeOperation = 'lighter';
    context.shadowBlur = 5;
    context.shadowColor = 'rgba(205,228,255,0.55)';
    for (const particle of particles) {
        if (animate) {
            particle.age += delta;
            if (particle.age < 2.1) {
                particle.y -= particle.speed * delta * 60;
                particle.x += Math.sin(time * 0.0012 + particle.phase) * delta * 22;
            } else {
                const target = heartPoint(particle);
                const pull = 1 - Math.exp(-delta * (particle.age < 5 ? 1.4 : 0.68));
                particle.x += (target.x - particle.x) * pull;
                particle.y += (target.y - particle.y) * pull;
            }
            if (particle.age > 7.6) {
                resetParticle(particle);
            }
        }
        context.fillStyle = `rgba(${particle.color},${particle.alpha})`;
        context.beginPath();
        context.arc(particle.x, particle.y, particle.size, 0, Math.PI * 2);
        context.fill();
    }
    context.restore();
}

function drawBrideBackdrop(time: number): void {
    if (!context) {
        return;
    }
    const gradient = context.createLinearGradient(0, 0, 0, height);
    gradient.addColorStop(0, '#fff5f8');
    gradient.addColorStop(0.55, '#ffeaf0');
    gradient.addColorStop(1, '#f8dce6');
    context.fillStyle = gradient;
    context.fillRect(0, 0, width, height);

    const glowX = width * (0.52 + Math.sin(time * 0.00018) * 0.1);
    const glowY = height * (0.22 + Math.cos(time * 0.00014) * 0.05);
    const glow = context.createRadialGradient(
        glowX,
        glowY,
        0,
        glowX,
        glowY,
        Math.max(width, height) * 0.58
    );
    glow.addColorStop(0, 'rgba(255,170,196,0.28)');
    glow.addColorStop(0.48, 'rgba(255,188,207,0.1)');
    glow.addColorStop(1, 'rgba(255,255,255,0)');
    context.fillStyle = glow;
    context.fillRect(0, 0, width, height);
}

function drawBrideParticles(delta: number, time: number, animate: boolean): void {
    if (!context) {
        return;
    }
    context.save();
    context.shadowBlur = 4;
    context.shadowColor = 'rgba(255,105,180,0.35)';
    for (const particle of particles) {
        if (animate) {
            particle.y += particle.speed * delta * 60;
            particle.x += Math.sin(time * 0.00085 + particle.phase) * particle.drift * delta;
            particle.rotation += particle.spin * delta * 60;
            if (particle.y > height + 30 || particle.x < -30 || particle.x > width + 30) {
                resetParticle(particle);
            }
        }
        context.save();
        context.translate(particle.x, particle.y);
        context.rotate(particle.rotation);
        context.fillStyle = `rgba(${particle.color},${particle.alpha})`;
        context.beginPath();
        if (particle.glow) {
            context.arc(0, 0, particle.size * 0.75, 0, Math.PI * 2);
        } else {
            context.ellipse(0, 0, particle.size * 1.3, particle.size * 0.58, 0, 0, Math.PI * 2);
        }
        context.fill();
        context.restore();
    }
    context.restore();
}

function drawButterflies(time: number, animate: boolean): void {
    if (!context) {
        return;
    }
    context.save();
    for (const butterfly of butterflies) {
        if (animate) {
            const angle = time * butterfly.speed + butterfly.phase;
            const nextX = butterfly.centerX + Math.cos(angle) * butterfly.orbitX;
            const nextY = butterfly.centerY + Math.sin(angle * 1.65) * butterfly.orbitY;
            butterfly.angle = Math.atan2(nextY - butterfly.y, nextX - butterfly.x);
            butterfly.x = nextX;
            butterfly.y = nextY;
            butterfly.trail.push({ x: nextX, y: nextY });
            if (butterfly.trail.length > 10) {
                butterfly.trail.shift();
            }
        }
        if (butterfly.trail.length > 1) {
            context.beginPath();
            context.moveTo(butterfly.trail[0].x, butterfly.trail[0].y);
            for (const point of butterfly.trail.slice(1)) {
                context.lineTo(point.x, point.y);
            }
            context.strokeStyle = 'rgba(255,105,180,0.14)';
            context.lineWidth = 0.8;
            context.stroke();
        }
        const flap = animate
            ? 0.35 + Math.abs(Math.sin(time * 0.008 + butterfly.phase)) * 0.7
            : 0.7;
        context.save();
        context.translate(butterfly.x, butterfly.y);
        context.rotate(butterfly.angle);
        context.fillStyle = 'rgba(255,150,190,0.46)';
        context.strokeStyle = 'rgba(255,255,255,0.62)';
        context.lineWidth = 0.7;
        for (const side of [-1, 1]) {
            context.beginPath();
            context.moveTo(0, 0);
            context.bezierCurveTo(
                side * (7 + flap * 6),
                -12,
                side * (21 + flap * 8),
                -8,
                0,
                2
            );
            context.bezierCurveTo(
                side * (16 + flap * 5),
                8,
                side * (7 + flap * 3),
                6,
                0,
                0
            );
            context.fill();
            context.stroke();
        }
        context.restore();
    }
    context.restore();
}

function drawFrame(time: number, delta: number, animate: boolean): void {
    if (!context) {
        return;
    }
    context.clearRect(0, 0, width, height);
    if (isGroom.value) {
        drawGroomBackdrop(time);
        drawWaves(time);
        drawHeartAura(time);
        drawGroomParticles(delta, time, animate);
    } else {
        drawBrideBackdrop(time);
        drawBrideParticles(delta, time, animate);
        drawButterflies(time, animate);
    }
}

function drawStaticFrame(): void {
    drawFrame(900, 0, false);
}

function renderFrame(time: number): void {
    if (!running) {
        return;
    }
    const delta = lastFrameTime === 0
        ? 1 / 60
        : Math.min((time - lastFrameTime) / 1000, 0.05);
    lastFrameTime = time;
    drawFrame(time, delta, true);
    sampledFrames += 1;
    if (sampleStart === 0) {
        sampleStart = time;
    } else if (time - sampleStart > 2000) {
        const fps = sampledFrames * 1000 / (time - sampleStart);
        if (fps < 42 && particles.length > 22) {
            particles.splice(-Math.max(1, Math.ceil(particles.length * 0.18)));
        }
        sampledFrames = 0;
        sampleStart = time;
    }
    frameId = window.requestAnimationFrame(renderFrame);
}

function stop(): void {
    running = false;
    window.cancelAnimationFrame(frameId);
}

function start(): void {
    if (running || !active.value || reducedMotion.value || document.hidden) {
        return;
    }
    running = true;
    lastFrameTime = 0;
    sampleStart = 0;
    sampledFrames = 0;
    frameId = window.requestAnimationFrame(renderFrame);
}

function syncCanvas(): void {
    if (!canvas.value) {
        return;
    }
    canvas.value.hidden = !active.value;
    document.body.classList.toggle('has-festive-canvas', active.value);
    document.body.classList.toggle('groom-particle-background', active.value && isGroom.value);
    document.body.classList.toggle('bride-particle-background', active.value && !isGroom.value);
    if (!active.value) {
        stop();
        context?.clearRect(0, 0, width, height);
        return;
    }
    resize();
    if (reducedMotion.value) {
        drawStaticFrame();
    } else {
        start();
    }
}

function handleResize(): void {
    window.clearTimeout(resizeTimer);
    resizeTimer = window.setTimeout(() => {
        resize();
        stop();
        start();
    }, 160);
}

function handleVisibility(): void {
    if (document.hidden) {
        stop();
    } else {
        start();
    }
}

function handleMotionChange(event: MediaQueryListEvent): void {
    reducedMotion.value = event.matches;
    stop();
    if (event.matches) {
        drawStaticFrame();
    } else {
        start();
    }
}

onMounted(() => {
    context = canvas.value?.getContext('2d') || null;
    motionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    motionQuery.addEventListener('change', handleMotionChange);
    window.addEventListener('resize', handleResize, { passive: true });
    document.addEventListener('visibilitychange', handleVisibility);
    syncCanvas();
});

watch(
    () => [props.role, ui.elderMode] as const,
    () => syncCanvas()
);

onBeforeUnmount(() => {
    stop();
    window.clearTimeout(resizeTimer);
    window.removeEventListener('resize', handleResize);
    document.removeEventListener('visibilitychange', handleVisibility);
    motionQuery?.removeEventListener('change', handleMotionChange);
    document.body.classList.remove(
        'has-festive-canvas',
        'groom-particle-background',
        'bride-particle-background'
    );
});
</script>

<template>
    <canvas
        ref="canvas"
        class="festive-canvas"
        :class="{
            'is-groom': role === 'GROOM',
            'is-bride': role === 'BRIDE'
        }"
        aria-hidden="true" />
</template>

<style scoped>
.festive-canvas {
    position: fixed;
    top: 0;
    left: 0;
    z-index: -2;
    display: block;
    width: 100vw;
    height: 100vh;
    pointer-events: none;
}
</style>

<style>
body.has-festive-canvas {
    background: transparent !important;
}
</style>
