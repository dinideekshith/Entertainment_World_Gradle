import { useEffect, useState } from 'react';

const CINEMA_SCENES = [
  {
    src: '/images/vendor-slide-2.jpg',
    caption: 'Live Concerts & Award Nights',
  },
  {
    src: '/images/studio-galaxy-stage.jpg',
    caption: 'Film Premieres & Studio Production',
  },
  {
    src: '/images/tour/tour-step4.jpg',
    caption: 'VIP Red Carpet & Stage Lighting',
  },
];

export default function EventStageIllustration() {
  const [sceneIdx, setSceneIdx] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setSceneIdx((prev) => (prev + 1) % CINEMA_SCENES.length);
    }, 4200);
    return () => clearInterval(timer);
  }, []);

  return (
    <div className="ew-ev-cinema-frame" aria-hidden="true">
      {CINEMA_SCENES.map((scene, idx) => (
        <img
          key={scene.src}
          src={scene.src}
          alt=""
          className={`ew-ev-cinema-img ${idx === sceneIdx ? 'is-active' : ''}`}
        />
      ))}
      <div className="ew-ev-cinema-grade" />
      <div className="ew-ev-cinema-beam" />
      <div className="ew-ev-cinema-caption">
        <span className="ew-ev-live-dot" />
        <span>{CINEMA_SCENES[sceneIdx].caption}</span>
      </div>
    </div>
  );
}
