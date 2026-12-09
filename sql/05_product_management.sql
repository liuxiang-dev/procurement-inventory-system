CREATE TABLE product_categories(
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE,
    status TINYINT NOT NULL DEFAULT 1 CHECK (status IN (0,1))
);

CREATE TABLE products (
                          id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          product_code VARCHAR(50) NOT NULL UNIQUE,
                          name VARCHAR(100) NOT NULL,
                          category_id BIGINT NOT NULL,
                          unit VARCHAR(20) NOT NULL,
                          reference_price DECIMAL(12,2) NOT NULL CHECK (reference_price >= 0),
                          status TINYINT NOT NULL DEFAULT 1 CHECK(status IN(0,1)),
                          CONSTRAINT fk_product_category
                                FOREIGN KEY (category_id)
                                REFERENCES product_categories(id)
);

CREATE TABLE suppliers(
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    supplier_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(50),
    phone VARCHAR(30),
    address VARCHAR(255) ,
    status TINYINT NOT NULL DEFAULT 1 CHECK(status IN(0,1))
)