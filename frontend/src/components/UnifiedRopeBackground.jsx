import { useEffect, useRef } from 'react';

export default function UnifiedRopeBackground() {
  const canvasRef = useRef(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const reducedMotion =
      window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    let viewW = window.innerWidth || 1280;
    let viewH = window.innerHeight || 800;

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      viewW = window.innerWidth || 1280;
      viewH = window.innerHeight || 800;
      canvas.width = Math.floor(viewW * dpr);
      canvas.height = Math.floor(viewH * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };

    resize();
    window.addEventListener('resize', resize, { passive: true });

    const starPalette = ['#7c3aed', '#ec4899', '#f59e0b'];
    const stars = Array.from({ length: 70 }, (_, i) => ({
      x: Math.random(),
      y: Math.random(),
      r: 1.1 + Math.random() * 2.0,
      vx: (Math.random() - 0.5) * 0.00024,
      vy: -0.00016 - Math.random() * 0.00028,
      tw: Math.random() * Math.PI * 2,
      color: starPalette[i % starPalette.length],
    }));

    const ropeConfigs = [
      { yBase: 0.22, amp: 0.15, freq: 2.8, speed: 0.9, scale: 1.05, c: ['#7c3aed', '#ec4899', '#6366f1'] },
      { yBase: 0.43, amp: 0.19, freq: 2.3, speed: -0.7, scale: 0.95, c: ['#ec4899', '#f59e0b', '#8b5cf6'] },
      { yBase: 0.64, amp: 0.17, freq: 3.1, speed: 0.8, scale: 1.0, c: ['#6366f1', '#38bdf8', '#a855f7'] },
      { yBase: 0.84, amp: 0.13, freq: 2.5, speed: -0.6, scale: 0.88, c: ['#a855f7', '#f472b6', '#7c3aed'] },
    ];

    const BASE_ROPE_WIDTH = 1.1;

    const drawStar = (x, y, r, color, alpha) => {
      ctx.save();
      ctx.globalAlpha = alpha;
      ctx.fillStyle = color;
      ctx.beginPath();
      for (let i = 0; i < 4; i++) {
        const a = (i * Math.PI) / 2;
        const ox = x + Math.cos(a) * r * 2.0;
        const oy = y + Math.sin(a) * r * 2.0;
        const ix = x + Math.cos(a + Math.PI / 4) * r * 0.6;
        const iy = y + Math.sin(a + Math.PI / 4) * r * 0.6;
        if (i === 0) ctx.moveTo(ox, oy);
        else ctx.lineTo(ox, oy);
        ctx.lineTo(ix, iy);
      }
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    };

    const drawThinRope = (points, t, width, c1, c2, c3, dashSpeed) => {
      ctx.save();
      ctx.beginPath();
      ctx.moveTo(points[0].x, points[0].y);
      for (let i = 1; i < points.length; i++) {
        const p0 = points[i - 1];
        const p1 = points[i];
        ctx.quadraticCurveTo(p0.x, p0.y, (p0.x + p1.x) * 0.5, (p0.y + p1.y) * 0.5);
      }
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';

      ctx.strokeStyle = 'rgba(124, 58, 237, 0.10)';
      ctx.lineWidth = width + 3.2;
      ctx.stroke();

      const grad = ctx.createLinearGradient(0, 0, viewW, viewH);
      grad.addColorStop(0, c1);
      grad.addColorStop(0.5, c2);
      grad.addColorStop(1, c3);
      ctx.strokeStyle = grad;
      ctx.lineWidth = width;
      ctx.stroke();

      if (!reducedMotion) {
        ctx.strokeStyle = 'rgba(255, 255, 255, 0.65)';
        ctx.lineWidth = Math.max(0.5, width * 0.35);
        ctx.setLineDash([6, 10]);
        ctx.lineDashOffset = -t * dashSpeed;
        ctx.stroke();
      }
      ctx.restore();
    };

    let t = 0;
    let rafId = 0;

    const frame = () => {
      if (!document.hidden) {
        if (!reducedMotion) t += 0.022;
        const w = viewW;
        const h = viewH;
        const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
        const scrollRatio = Math.min(1, Math.max(0, window.scrollY / maxScroll));

        const bg = ctx.createLinearGradient(0, 0, w, h);
        bg.addColorStop(0, '#ffffff');
        bg.addColorStop(1, '#faf8ff');
        ctx.fillStyle = bg;
        ctx.fillRect(0, 0, w, h);

        for (const s of stars) {
          if (!reducedMotion) {
            s.x = (s.x + s.vx + 1) % 1;
            s.y = (s.y + s.vy + 1) % 1;
          }
          const alpha = reducedMotion ? 0.45 : 0.32 + 0.55 * Math.abs(Math.sin(t * 1.4 + s.tw));
          drawStar(s.x * w, s.y * h, s.r, s.color, alpha);
        }

        const steps = 48;
        ropeConfigs.forEach((cfg, idx) => {
          const pts = [];
          for (let i = 0; i <= steps; i++) {
            const u = i / steps;
            const x = u * (w + 30) - 15;
            const y =
              h * cfg.yBase +
              Math.sin(u * Math.PI * cfg.freq + t * cfg.speed - scrollRatio * 2.4 + idx * 1.15) *
                (h * cfg.amp);
            pts.push({ x, y });
          }
          drawThinRope(
            pts,
            t + idx,
            BASE_ROPE_WIDTH * cfg.scale,
            cfg.c[0],
            cfg.c[1],
            cfg.c[2],
            cfg.speed > 0 ? 34 : -34
          );
        });
      }
      rafId = requestAnimationFrame(frame);
    };

    rafId = requestAnimationFrame(frame);

    return () => {
      cancelAnimationFrame(rafId);
      window.removeEventListener('resize', resize);
    };
  }, []);

  return (
    <canvas
      ref={canvasRef}
      aria-hidden="true"
      className="pointer-events-none fixed inset-0 z-0 h-screen w-screen"
    />
  );
}
