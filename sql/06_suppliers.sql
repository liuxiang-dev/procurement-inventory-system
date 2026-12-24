
CREATE TABLE suppliers(
                          id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          supplier_code VARCHAR(50) NOT NULL UNIQUE,
                          name VARCHAR(100) NOT NULL,
                          contact_person VARCHAR(50),
                          phone VARCHAR(30),
                          address VARCHAR(255) ,
                          status TINYINT NOT NULL DEFAULT 1 CHECK(status IN(0,1))
);
