import { useState } from "react";
import { X, ChevronLeft, ChevronRight, ZoomIn } from "lucide-react";
import "../styles/Gallery.css";

const allPhotos = [
  {
    src: "/images/gallery/campus-walkway.jpg",
    title: "BDU Campus Walkway",
    description: "The iconic paved walkway through the beautifully landscaped gardens of Bahir Dar University.",
    category: "Campus",
  },
  {
    src: "/images/gallery/campus-garden.jpg",
    title: "Campus Garden",
    description: "Aerial view of the lush green campus grounds and residential buildings of Bahir Dar University.",
    category: "Campus",
  },
  {
    src: "/images/gallery/technology-campus.jpg",
    title: "Bahir Dar Institute of Technology",
    description: "The main gate and building of the Bahir Dar Institute of Technology (BiT), established in 1963.",
    category: "Buildings",
  },
  {
    src: "/images/gallery/library.jpg",
    title: "University Library & Fountain",
    description: "The central library building with its landmark fountain, a gathering place for students and staff.",
    category: "Buildings",
  },
  {
    src: "/images/gallery/student-area.jpg",
    title: "BDU Graduation Ceremony",
    description: "Graduates and faculty celebrating at the annual Bahir Dar University graduation ceremony.",
    category: "Events",
  },
  {
    src: "/images/gallery/university-building.jpg",
    title: "University Main Building",
    description: "One of the main academic buildings on the Bahir Dar University campus.",
    category: "Buildings",
  },
  {
    src: "/images/gallery/university-compound.jpg",
    title: "University Compound",
    description: "The expansive university compound that houses faculties, institutes, and student facilities.",
    category: "Campus",
  },
];

const CATEGORIES = ["All", "Campus", "Buildings", "Events"];

export default function Gallery() {
  const [activeCategory, setActiveCategory] = useState("All");
  const [lightboxIndex, setLightboxIndex] = useState(null);

  const filtered =
    activeCategory === "All"
      ? allPhotos
      : allPhotos.filter((p) => p.category === activeCategory);

  const openLightbox = (index) => setLightboxIndex(index);
  const closeLightbox = () => setLightboxIndex(null);

  const prevPhoto = () =>
    setLightboxIndex((i) => (i - 1 + filtered.length) % filtered.length);
  const nextPhoto = () =>
    setLightboxIndex((i) => (i + 1) % filtered.length);

  const handleKeyDown = (e) => {
    if (lightboxIndex === null) return;
    if (e.key === "ArrowLeft")  prevPhoto();
    if (e.key === "ArrowRight") nextPhoto();
    if (e.key === "Escape")     closeLightbox();
  };

  const currentPhoto = lightboxIndex !== null ? filtered[lightboxIndex] : null;

  return (
    <div className="gallery-page" onKeyDown={handleKeyDown} tabIndex={-1}>

      {/* ── Hero ─────────────────────────────────────── */}
      <section className="gallery-page-hero">
        <div className="gallery-page-hero-content">
          <span className="gallery-page-label">BAHIR DAR UNIVERSITY</span>
          <h1>University Gallery</h1>
          <p>
            Explore the beautiful campuses, buildings, and vibrant life of
            Bahir Dar University — Wisdom at the Source of the Blue Nile.
          </p>
        </div>
      </section>

      {/* ── Filter tabs ───────────────────────────────── */}
      <div className="gallery-page-filters">
        {CATEGORIES.map((cat) => (
          <button
            key={cat}
            className={`gallery-filter-btn ${activeCategory === cat ? "active" : ""}`}
            onClick={() => setActiveCategory(cat)}
          >
            {cat}
            <span className="gallery-filter-count">
              {cat === "All" ? allPhotos.length : allPhotos.filter((p) => p.category === cat).length}
            </span>
          </button>
        ))}
      </div>

      {/* ── Grid ─────────────────────────────────────── */}
      <div className="gallery-page-grid">
        {filtered.map((photo, index) => (
          <div
            key={photo.title}
            className="gallery-page-item"
            onClick={() => openLightbox(index)}
            role="button"
            tabIndex={0}
            onKeyDown={(e) => e.key === "Enter" && openLightbox(index)}
            aria-label={`View ${photo.title}`}
          >
            <img src={photo.src} alt={photo.title} />
            <div className="gallery-page-overlay">
              <div className="gallery-page-overlay-content">
                <ZoomIn size={28} color="#fff" />
                <h3>{photo.title}</h3>
                <span className="gallery-page-category-tag">{photo.category}</span>
              </div>
            </div>
          </div>
        ))}
      </div>

      {filtered.length === 0 && (
        <div className="gallery-page-empty">
          <p>No photos in this category yet.</p>
        </div>
      )}

      {/* ── Lightbox ─────────────────────────────────── */}
      {currentPhoto && (
        <div className="gallery-lightbox" onClick={closeLightbox} role="dialog" aria-modal="true">
          <div className="gallery-lightbox-inner" onClick={(e) => e.stopPropagation()}>

            {/* Close */}
            <button className="gallery-lightbox-close" onClick={closeLightbox} aria-label="Close">
              <X size={22} />
            </button>

            {/* Prev */}
            <button className="gallery-lightbox-prev" onClick={prevPhoto} aria-label="Previous photo">
              <ChevronLeft size={28} />
            </button>

            {/* Image */}
            <div className="gallery-lightbox-img-wrap">
              <img src={currentPhoto.src} alt={currentPhoto.title} />
            </div>

            {/* Next */}
            <button className="gallery-lightbox-next" onClick={nextPhoto} aria-label="Next photo">
              <ChevronRight size={28} />
            </button>

            {/* Caption */}
            <div className="gallery-lightbox-caption">
              <span className="gallery-lightbox-category">{currentPhoto.category}</span>
              <h3>{currentPhoto.title}</h3>
              <p>{currentPhoto.description}</p>
              <span className="gallery-lightbox-counter">
                {lightboxIndex + 1} / {filtered.length}
              </span>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
