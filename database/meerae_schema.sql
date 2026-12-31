-- ============================================================
-- MeeraE Developer - MySQL Database Schema
-- Compatible with MySQL 8.0+ / MySQL Workbench
-- ============================================================

CREATE DATABASE IF NOT EXISTS meerae_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE meerae_db;

-- 1. Users Table (Authentication & Role Management)
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('CLIENT', 'OWNER') NOT NULL DEFAULT 'CLIENT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Projects Table (Residential & Commercial Developments)
CREATE TABLE IF NOT EXISTS projects (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(150) NOT NULL,
    property_type VARCHAR(80) NOT NULL,
    status VARCHAR(60) NOT NULL DEFAULT 'Ongoing',
    price_range VARCHAR(80) DEFAULT 'On Request',
    area_sqft VARCHAR(80) DEFAULT NULL,
    short_description VARCHAR(400) NOT NULL,
    full_description TEXT,
    image_path VARCHAR(255) DEFAULT 'assets/images/project-default.jpg',
    amenities TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 3. Clients Table
CREATE TABLE IF NOT EXISTS clients (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    address VARCHAR(255) DEFAULT '',
    project_id INT DEFAULT NULL,
    unit_number VARCHAR(50) DEFAULT 'TBD',
    is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_client_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_client_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 4. Owners Table
CREATE TABLE IF NOT EXISTS owners (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    designation VARCHAR(100) DEFAULT 'Managing Director',
    bio TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_owner_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. Enquiries Table
CREATE TABLE IF NOT EXISTS enquiries (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL,
    mobile VARCHAR(25) NOT NULL,
    interested_project VARCHAR(150) NOT NULL,
    property_type VARCHAR(80) NOT NULL,
    budget_range VARCHAR(80) NOT NULL,
    message TEXT,
    status ENUM('New', 'Contacted', 'Site Visit Scheduled', 'Closed') NOT NULL DEFAULT 'New',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 6. Agreements Table (PDF Agreements Assigned to Clients)
CREATE TABLE IF NOT EXISTS agreements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    client_id INT NOT NULL,
    project_id INT DEFAULT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    file_path VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_size BIGINT DEFAULT 0,
    status ENUM('Active', 'Pending', 'Completed') NOT NULL DEFAULT 'Active',
    uploaded_by INT NOT NULL,
    upload_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_agreement_client FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE,
    CONSTRAINT fk_agreement_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_agreement_uploader FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. Complaints Table
CREATE TABLE IF NOT EXISTS complaints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    client_id INT NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('Pending', 'In Progress', 'Resolved', 'Rejected') NOT NULL DEFAULT 'Pending',
    owner_response TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaint_client FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. Complaint Images Table
CREATE TABLE IF NOT EXISTS complaint_images (
    id INT AUTO_INCREMENT PRIMARY KEY,
    complaint_id INT NOT NULL,
    image_path VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaint_img FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. Documents Table (Property & Legal Documents for Clients)
CREATE TABLE IF NOT EXISTS documents (
    id INT AUTO_INCREMENT PRIMARY KEY,
    client_id INT DEFAULT NULL,
    project_id INT DEFAULT NULL,
    title VARCHAR(180) NOT NULL,
    category VARCHAR(80) NOT NULL DEFAULT 'Property Document',
    description TEXT,
    file_path VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_size BIGINT DEFAULT 0,
    uploaded_by INT NOT NULL,
    upload_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doc_client FOREIGN KEY (client_id) REFERENCES clients(id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_doc_uploader FOREIGN KEY (uploaded_by) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 10. Blogs Table
CREATE TABLE IF NOT EXISTS blogs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL UNIQUE,
    category VARCHAR(80) NOT NULL,
    short_description VARCHAR(400) NOT NULL,
    content TEXT NOT NULL,
    image_path VARCHAR(255) DEFAULT 'assets/images/blog-default.jpg',
    author_name VARCHAR(100) DEFAULT 'MeeraE Editorial',
    published_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 11. Email Logs Table (Audit Trail for Automatic Email Notifications)
CREATE TABLE IF NOT EXISTS email_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    recipient_email VARCHAR(120) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    status ENUM('SENT', 'FAILED', 'SKIPPED') NOT NULL,
    error_message TEXT,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 12. Password Resets Table (Forgot Password Tokens)
CREATE TABLE IF NOT EXISTS password_resets (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_token_hash (token_hash),
    CONSTRAINT fk_password_resets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================
-- Seed Initial Luxury Projects
-- ============================================================
INSERT INTO projects (name, location, property_type, status, price_range, area_sqft, short_description, full_description, image_path, amenities)
SELECT * FROM (
    SELECT
        'MeeraE Imperial Crest' AS name,
        'Worli Sea Face, South Mumbai' AS location,
        'Ultra-Luxury Sky Residences' AS property_type,
        'Ready to Move' AS status,
        '₹ 14.5 Cr Onwards' AS price_range,
        '3,400 - 5,800 sq.ft.' AS area_sqft,
        'Bespoke 4 & 5 BHK sea-facing residences crafted with Italian marble, private elevator lobbies, and panoramic Arabian Sea views.' AS short_description,
        'Rising 62 storeys above Worli Sea Face, MeeraE Imperial Crest redefines bespoke urban living. Every residence features floor-to-ceiling acoustic glazing, private sundecks, automated climate and lighting control, and access to an exclusive 35,000 sq.ft. sky clubhouse.' AS full_description,
        'https://images.unsplash.com/photo-1600596542815-ffad4c1539a9?auto=format&fit=crop&w=1200&q=80' AS image_path,
        'Infinity Sky Pool, Private Concierge, Helipad Access, Wellness Spa, Valet Lounge, 5-Tier Security' AS amenities
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'MeeraE Imperial Crest');

INSERT INTO projects (name, location, property_type, status, price_range, area_sqft, short_description, full_description, image_path, amenities)
SELECT * FROM (
    SELECT
        'The Aurelia Residences',
        'Banjara Hills, Hyderabad',
        'Luxury Apartments & Penthouses',
        'Ongoing',
        '₹ 4.8 Cr Onwards',
        '2,650 - 4,200 sq.ft.',
        'Low-density architectural sanctuary surrounded by lush landscaped courtyards, private plunge pools, and timeless stone facades.',
        'Designed for discerning families, The Aurelia Residences blends classical proportions with contemporary engineering. Only two residences per floor ensure unmatched privacy, cross-ventilation, and serene green views.',
        'https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=1200&q=80',
        'Temperature-Controlled Pool, Private Theatre, Sculpted Zen Gardens, EV Charging Bays, Clubhouse'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'The Aurelia Residences');

INSERT INTO projects (name, location, property_type, status, price_range, area_sqft, short_description, full_description, image_path, amenities)
SELECT * FROM (
    SELECT
        'MeeraE Crown Boulevard',
        'BKC Annex, Mumbai',
        'Grade-A Commercial & Retail',
        'New Launch',
        '₹ 8.2 Cr Onwards',
        '1,800 - 12,000 sq.ft.',
        'LEED Platinum certified commercial tower featuring double-height designer lobbies, luxury retail promenades, and smart office suites.',
        'Crafted for global enterprises and flagship luxury brands, MeeraE Crown Boulevard delivers column-free floor plates, high-speed destination-controlled elevators, and curated executive lounges.',
        'https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?auto=format&fit=crop&w=1200&q=80',
        'LEED Platinum Certified, High-Speed Elevators, Executive Sky Lounge, 24/7 Smart Access, Helideck'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'MeeraE Crown Boulevard');

INSERT INTO projects (name, location, property_type, status, price_range, area_sqft, short_description, full_description, image_path, amenities)
SELECT * FROM (
    SELECT
        'MeeraE Serene Estates',
        'Koregaon Park, Pune',
        'Boutique Villa Apartments',
        'Ongoing',
        '₹ 6.1 Cr Onwards',
        '3,100 - 4,600 sq.ft.',
        'Biophilic luxury residences nestled amidst heritage banyan trees with wrap-around decks and artisanal woodwork.',
        'MeeraE Serene Estates celebrates indoor-outdoor living with expansive 12-foot decks, natural travertine flooring, and sustainable rainwater harvesting integrated into a boutique 28-residence enclave.',
        'https://images.unsplash.com/photo-1600607687939-ce8a6c25118c?auto=format&fit=crop&w=1200&q=80',
        'Botanical Walkway, Yoga Pavilion, Library Lounge, Pet Park, Smart Home Automation'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'MeeraE Serene Estates');

-- ============================================================
-- Seed Initial Blog Posts
-- ============================================================
INSERT INTO blogs (title, slug, category, short_description, content, image_path, author_name, published_date)
SELECT * FROM (
    SELECT
        'The Architecture of Quiet Luxury in Modern Indian Residences',
        'architecture-of-quiet-luxury-modern-indian-residences',
        'Interior Design',
        'How natural stone, acoustic serenity, and thoughtful daylighting are replacing ostentatious opulence in ultra-luxury homes.',
        'True luxury is felt in proportion, materiality, and silence. Across MeeraE Developer developments, our design philosophy prioritizes warm travertine, brushed bronze accents, triple-glazed acoustic facades, and generous ceiling heights that allow natural light to sculpt every room throughout the day. Rather than fleeting trends, we craft timeless spaces that age with grace and elevate everyday rituals.',
        'https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1000&q=80',
        'Aarav Mehta, Chief Architect',
        '2026-11-18'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM blogs WHERE slug = 'architecture-of-quiet-luxury-modern-indian-residences');

INSERT INTO blogs (title, slug, category, short_description, content, image_path, author_name, published_date)
SELECT * FROM (
    SELECT
        'What to Verify Before Signing a Luxury Residential Agreement',
        'what-to-verify-before-signing-luxury-residential-agreement',
        'Buying Guide',
        'A comprehensive checklist covering RERA registration, carpet area disclosures, structural warranties, and escrow transparency.',
        'Acquiring a flagship residence is both an emotional milestone and a major capital decision. Buyers should always verify RERA registration numbers, examine sanctioned floor plans, confirm carpet-to-built-up ratios, and review defect liability clauses. At MeeraE Developer, every client receives transparent digital access to their agreements and milestone documents directly through their private Client Portal.',
        'https://images.unsplash.com/photo-1560518883-ce09059eeffa?auto=format&fit=crop&w=1000&q=80',
        'MeeraE Legal Advisory',
        '2026-12-02'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM blogs WHERE slug = 'what-to-verify-before-signing-luxury-residential-agreement');

INSERT INTO blogs (title, slug, category, short_description, content, image_path, author_name, published_date)
SELECT * FROM (
    SELECT
        'MeeraE Imperial Crest Completes Structural Top-Out Ahead of Schedule',
        'meerae-imperial-crest-completes-structural-top-out',
        'Construction Updates',
        'Our flagship 62-storey sea-facing tower reaches its pinnacle with zero lost-time safety incidents and precision post-tensioned slabs.',
        'We are proud to announce the structural top-out of MeeraE Imperial Crest at Worli Sea Face, achieved three weeks ahead of our committed milestone. Utilizing high-grade M80 concrete, wind-tunnel-tested facade engineering, and rigorous 48-point quality audits on every pour, our engineering team continues to set benchmarks in luxury high-rise execution.',
        'https://images.unsplash.com/photo-1541888946425-d81bb19240f5?auto=format&fit=crop&w=1000&q=80',
        'MeeraE Engineering Desk',
        '2026-12-15'
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM blogs WHERE slug = 'meerae-imperial-crest-completes-structural-top-out');
