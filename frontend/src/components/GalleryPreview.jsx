import { Link } from "react-router-dom";
import "../styles/GalleryPreview.css";

const galleryImages = [
  {
    src: "/images/gallery/campus-walkway.jpg",
    title: "BDU Campus Walkway",
    large: true,
  },
  {
    src: "/images/gallery/campus-garden.jpg",
    title: "Campus Garden",
  },
  {
    src: "/images/gallery/technology-campus.jpg",
    title: "Bahir Dar Institute of Technology",
  },
  {
    src: "/images/gallery/library.jpg",
    title: "University Library & Fountain",
  },
  {
    src: "/images/gallery/student-area.jpg",
    title: "BDU Graduation Ceremony",
  },
  {
    src: "/images/gallery/university-building.jpg",
    title: "University Building",
  },
  {
    src: "/images/gallery/university-compound.jpg",
    title: "University Compound",
  },
];

export default function GalleryPreview() {
  return (
    <section className="gallery-preview">
      <div className="gallery-header">
        <div>
          <span>BAHIR DAR UNIVERSITY</span>
          <h2>Gallery</h2>
        </div>
        <Link to="/gallery" className="view-gallery">
          View Gallery <span>→</span>
        </Link>
      </div>

      <div className="gallery-grid">
        {galleryImages.map((photo) => (
          <Link
            to="/gallery"
            key={photo.title}
            className={`gallery-item ${photo.large ? "gallery-large" : ""}`}
          >
            <img
              src={photo.src}
              alt={photo.title}
              onError={(e) => {
                e.currentTarget.style.display = "none";
              }}
            />
            <div className="gallery-caption">
              <h3>{photo.title}</h3>
            </div>
          </Link>
        ))}
      </div>
    </section>
  );
}
