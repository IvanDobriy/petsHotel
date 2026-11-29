CREATE TABLE pets (
    id BIGSERIAL PRIMARY KEY,
    owner_name VARCHAR(255) NOT NULL,
    owner_phone VARCHAR(20) NOT NULL,
    name VARCHAR(255) NOT NULL,
    species VARCHAR(20) NOT NULL CHECK (species IN ('CAT','DOG','RABBIT','BIRD','OTHER')),
    breed VARCHAR(255),
    birth_date DATE,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (owner_phone, name)
);
CREATE INDEX pets_owner_phone_idx ON pets(owner_phone);
CREATE INDEX pets_name_idx ON pets(name);
