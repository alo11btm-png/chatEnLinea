-- MySQL 8.x
CREATE DATABASE IF NOT EXISTS ChatTcp
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE ChatTcp;

-- Usuarios (PBKDF2)
CREATE TABLE IF NOT EXISTS users (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  display_name VARCHAR(80) NULL,
  bio VARCHAR(280) NULL,
  avatar_url VARCHAR(255) NULL,
  password_hash VARBINARY(32) NOT NULL,
  password_salt VARBINARY(16) NOT NULL,
  password_iterations INT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_username (username)
);

-- Contactos (relación dirigida: A agrega a B)
CREATE TABLE IF NOT EXISTS contacts (
  user_id BIGINT UNSIGNED NOT NULL,
  contact_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, contact_id),
  CONSTRAINT fk_contacts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_contacts_contact FOREIGN KEY (contact_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Grupos
CREATE TABLE IF NOT EXISTS groups (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  owner_id BIGINT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_groups_owner (owner_id),
  CONSTRAINT fk_groups_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS group_members (
  group_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  role ENUM('OWNER','ADMIN','MEMBER') NOT NULL DEFAULT 'MEMBER',
  joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (group_id, user_id),
  CONSTRAINT fk_gm_group FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE CASCADE,
  CONSTRAINT fk_gm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Mensajes (contenido siempre cifrado E2E)
CREATE TABLE IF NOT EXISTS messages (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  msg_uid CHAR(36) NOT NULL,
  kind ENUM('DM','GROUP','FILE_DM','FILE_GROUP') NOT NULL,
  sender_id BIGINT UNSIGNED NOT NULL,
  recipient_user_id BIGINT UNSIGNED NULL,
  group_id BIGINT UNSIGNED NULL,
  ciphertext MEDIUMTEXT NULL,              -- mensajes de texto (Base64 de IV||ciphertext+tag)
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_messages_uid (msg_uid),
  KEY ix_messages_recipient (recipient_user_id, created_at),
  KEY ix_messages_group (group_id, created_at),
  CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE RESTRICT,
  CONSTRAINT fk_messages_recipient FOREIGN KEY (recipient_user_id) REFERENCES users(id) ON DELETE SET NULL,
  CONSTRAINT fk_messages_group FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE SET NULL
);

-- Archivos (ciphertext binario, máximo 10MB por requisito)
CREATE TABLE IF NOT EXISTS message_files (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  message_id BIGINT UNSIGNED NOT NULL,
  filename VARCHAR(255) NOT NULL,
  mime VARCHAR(120) NULL,
  size_bytes INT UNSIGNED NOT NULL,
  ciphertext LONGBLOB NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_message_files_message (message_id),
  CONSTRAINT fk_files_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE
);

-- Entrega/lectura (para DM y para cada miembro en grupos)
CREATE TABLE IF NOT EXISTS message_receipts (
  message_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL,
  delivered_at TIMESTAMP NULL,
  read_at TIMESTAMP NULL,
  PRIMARY KEY (message_id, user_id),
  KEY ix_receipts_user (user_id, delivered_at),
  CONSTRAINT fk_receipts_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE,
  CONSTRAINT fk_receipts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Logs básicos del servidor
CREATE TABLE IF NOT EXISTS server_events (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ts TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  type VARCHAR(40) NOT NULL,
  detail TEXT NULL,
  PRIMARY KEY (id),
  KEY ix_events_ts (ts)
);

