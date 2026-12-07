import { useState } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import Navbar from './components/Navbar';
import HeroSlider from './components/HeroSlider';
import WorkspaceDashboards from './components/WorkspaceDashboards';
import HowItWorksAndRoles from './components/HowItWorksAndRoles';
import StatsAndTestimonials from './components/StatsAndTestimonials';
import { ContactModal, Footer, PortalModal } from './components/FooterAndModals';
import UnifiedRopeBackground from './components/UnifiedRopeBackground';
import EventManagementLogin from './pages/EventManagementLogin';
import BrandPromotionsLogin from './pages/BrandPromotionsLogin';

function HomePage() {
  const [portalMode, setPortalMode] = useState(null);
  const [contactOpen, setContactOpen] = useState(false);

  return (
    <div id="top" className="relative min-h-screen text-slate-900">
      <UnifiedRopeBackground />
      <div className="relative z-10">
        <Navbar onOpenPortal={setPortalMode} />
        <main>
          <HeroSlider />
          <WorkspaceDashboards />
          <HowItWorksAndRoles />
          <StatsAndTestimonials />
        </main>
        <Footer onOpenContact={() => setContactOpen(true)} />
        <PortalModal mode={portalMode} onClose={() => setPortalMode(null)} />
        <ContactModal open={contactOpen} onClose={() => setContactOpen(false)} />
      </div>
    </div>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/events-login" element={<EventManagementLogin />} />
        <Route path="/events-login.html" element={<EventManagementLogin />} />
        <Route path="/brands-login" element={<BrandPromotionsLogin />} />
        <Route path="/brands-login.html" element={<BrandPromotionsLogin />} />
      </Routes>
    </BrowserRouter>
  );
}
