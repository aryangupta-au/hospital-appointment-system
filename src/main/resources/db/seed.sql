-- Fictional seed data for local development only. No real people.
INSERT INTO departments (name, description) VALUES
  ('Cardiology', 'Heart and cardiovascular care'),
  ('Paediatrics', 'Children and adolescent health'),
  ('Orthopaedics', 'Bones, joints and sports injuries'),
  ('General Medicine', 'General consultations and referrals')
ON CONFLICT (name) DO NOTHING;

INSERT INTO doctors (full_name, department_id, specialisation, email, phone)
SELECT 'Dr Maya Chen (fictional)', id, 'Cardiologist', 'maya.chen@example.invalid', '+61 400 000 001'
FROM departments WHERE name = 'Cardiology'
ON CONFLICT (email) DO NOTHING;

INSERT INTO doctors (full_name, department_id, specialisation, email, phone)
SELECT 'Dr Liam Walker (fictional)', id, 'Paediatrician', 'liam.walker@example.invalid', '+61 400 000 002'
FROM departments WHERE name = 'Paediatrics'
ON CONFLICT (email) DO NOTHING;

INSERT INTO patients (first_name, last_name, email, phone, date_of_birth) VALUES
  ('Ava', 'Example', 'ava.example@example.invalid', '+61 400 000 101', '1992-04-12'),
  ('Noah', 'Sample', 'noah.sample@example.invalid', '+61 400 000 102', '1988-09-03')
ON CONFLICT (email) DO NOTHING;
