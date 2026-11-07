const http = require('http');

async function run() {
  const regData = JSON.stringify({ firstName: 'Super Admin', email: 'superadmin@veltrizkart.com', password: 'password', phone: '1234567890', role: 'CUSTOMER' });
  const regReq = http.request({ hostname: 'localhost', port: 8081, path: '/api/auth/register', method: 'POST', headers: { 'Content-Type': 'application/json', 'Content-Length': regData.length } }, (res) => {
    let body = ''; res.on('data', c => body += c); res.on('end', async () => {
      console.log('Register status:', res.statusCode, body);
      
      const { Client } = require('pg');
      const client = new Client({ user: 'veltrizkart', password: 'veltrizkart_local_password', host: 'localhost', port: 5432, database: 'veltrizkart' });
      await client.connect();
      const urRes = await client.query("SELECT id FROM users WHERE email = 'superadmin@veltrizkart.com'");
      if (urRes.rows.length > 0) {
        const userId = urRes.rows[0].id;
        await client.query("DELETE FROM user_roles WHERE user_id = $1", [userId]);
        await client.query("INSERT INTO user_roles (user_id, role_id) SELECT $1, id FROM roles WHERE name = 'ADMIN'", [userId]);
        console.log('Promoted superadmin to ADMIN');
      }
      await client.end();
      
      const loginData = JSON.stringify({ email: 'superadmin@veltrizkart.com', password: 'password' });
      const loginReq = http.request({ hostname: 'localhost', port: 8081, path: '/api/auth/login', method: 'POST', headers: { 'Content-Type': 'application/json', 'Content-Length': loginData.length } }, (lRes) => {
        let lBody = ''; lRes.on('data', c => lBody += c); lRes.on('end', () => {
          console.log('Login status:', lRes.statusCode, lBody.substring(0, 50));
          if (lRes.statusCode === 200) {
            const token = JSON.parse(lBody).token;
            const dashReq = http.request({ hostname: 'localhost', port: 8081, path: '/api/admin/dashboard', method: 'GET', headers: { 'Authorization': 'Bearer ' + token } }, (dRes) => {
              let dBody = ''; dRes.on('data', c => dBody += c); dRes.on('end', () => {
                console.log('Dashboard status:', dRes.statusCode);
                console.log('Dashboard body:', dBody.substring(0, 100));
              });
            });
            dashReq.end();
          }
        });
      });
      loginReq.write(loginData); loginReq.end();
    });
  });
  regReq.write(regData); regReq.end();
}
run().catch(console.error);
