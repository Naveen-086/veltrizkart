const { Client } = require('pg');
const client = new Client({ user: 'veltrizkart', password: 'veltrizkart_local_password', host: 'localhost', port: 5432, database: 'veltrizkart' });
async function run() {
  await client.connect();
  const hash = '$2a$10$8.UnVuG9HLROJ8IY5OQCE.V4r4r/Fq.4I5C2J9L3Nqj0qD6y9Q.eO';
  await client.query('UPDATE users SET password_hash = $1 WHERE email = $2', [hash, 'admin@veltrizkart.com']);
  console.log('Password updated perfectly');
  await client.end();
}
run().catch(console.error);
