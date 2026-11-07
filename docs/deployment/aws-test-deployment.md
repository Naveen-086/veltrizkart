# AWS single-EC2 pilot deployment (console-first)

> This is the AWS EC2 pilot path for V1 readiness work. It remains a
> **test-only deployment** until the production blockers below are closed.
> For the previously evaluated Railway/Netlify path, see
> [railway-netlify-deployment.md](railway-netlify-deployment.md).

## Status and architecture

The deployment workflow is implemented but has **not** been run against AWS. It uses:

- One Ubuntu 24.04 EC2 instance in `ap-south-1`, running the frontend, backend, PostgreSQL, Redis, and Caddy in Docker Compose.
- A free DuckDNS hostname with Caddy-managed Let's Encrypt HTTPS.
- Private ECR repositories for backend and frontend images.
- GitHub Actions OIDC to push images and Systems Manager (SSM) Run Command to deploy them. No long-lived AWS access key is stored in GitHub.
- One SSM Parameter Store `SecureString` for the application environment. It is read only by the EC2 instance role.
- Product image uploads are stored in one S3 bucket. The backend uses the EC2 instance role; it does not need stored AWS access keys.

This is a **pilot/test topology, not a production-ready architecture**. It has a
single point of failure and no verified backup/restore or rollback. PostgreSQL,
Redis, legacy image files, and TLS certificates live on the instance's Docker
volumes; loss or corruption of the instance/volume can lose application data
and legacy images. New product images survive EC2 replacement in S3. When S3
storage is enabled, legacy local image files are not publicly served; migrate
their files and database URLs to S3 before switching an existing installation.
Use test data only until recovery has been rehearsed.

Do not use the AWS root user's access keys or store AWS credentials in GitHub.
Use the root account only for initial account administration; the EC2 instance
role and GitHub OIDC role below provide scoped access without long-lived keys.
The production Spring profile requires an explicit Cashfree payment and payout
environment. When set to `production`, startup also fails if the corresponding
production credentials are missing or an API URL points at the sandbox host.
The API URLs are derived from the environment by default.

## Important cost limits

Create a **$5 monthly AWS Budgets cost budget** before launching anything, with actual-cost notifications at 80% and 100%, and a forecast notification at 100%. Send alerts to an email you monitor. A budget is an alert, not a spending cap; AWS says cost data and notifications can be delayed. The $200 credit balance does not guarantee every resource or usage is free.

EC2, its EBS volume, public IPv4, ECR image storage, data transfer, and any
retained snapshots may incur charges. Credits are temporary and do not make a
service free. Use the AWS Pricing Calculator for the selected region and
instance before launch. Avoid NAT Gateways and load balancers for this pilot.
Check the Billing console during the test and terminate/delete resources when
done. A very small instance may run out of memory while Next.js, Spring Boot,
PostgreSQL, and Redis are running together; size it based on observed memory
use, not on a free-tier label.

## One-time setup in the AWS console

Use the AWS region selector to choose **Asia Pacific (Mumbai), `ap-south-1`** for every AWS resource below.

### 1. Review and push the intended repository changes

The repository is connected to GitHub. Review `git status` and stage only the
intended application and deployment files; do not stage `.env` files, local
credential helpers, or scratch files. Push the reviewed `main` branch and
confirm the Actions tab shows the CI workflow. Never add application secrets to
Git or GitHub Actions logs.

### 2. Create the HTTPS name

1. In DuckDNS, sign in and create a subdomain, such as `your-choice.duckdns.org`.
2. Keep the DuckDNS update token private. It is not needed by the app or deployment workflow.
3. After the EC2 instance is created, set the DuckDNS A record to its current public IPv4 address. If that address changes after a stop/start, update the record again.
4. The EC2 security group must allow inbound TCP ports 80 and 443 so Caddy can obtain and renew its certificate. Do not deploy until the DNS name resolves to the instance.

### 3. Create two private ECR repositories

Create these repositories in Elastic Container Registry:

- `veltrizkart-backend`
- `veltrizkart-frontend`

Keep them private. Consider enabling image scanning and a lifecycle policy that expires older test images.

### 3a. Create the product-image S3 bucket

Create a bucket in `ap-south-1` with a globally unique name. Enable default
server-side encryption, keep ACLs disabled (Bucket owner enforced), and leave
Block Public Access enabled. The bucket remains private. Admins receive
short-lived presigned URLs to review submissions; customers receive them only
for images whose product and image have both been approved. Keep the bucket
name and region for the SSM settings below.

The backend stores stable object URLs internally and signs read requests when
serving approved image URLs. For a bucket named
`veltrizkart-product-images-example`, set
`PRODUCT_IMAGE_PUBLIC_BASE_URL` to
`https://veltrizkart-product-images-example.s3.ap-south-1.amazonaws.com`.

Do not add a public-read bucket policy. Leave Block Public Access enabled.
The EC2 instance role needs object-level write, delete, and read permissions
only for `product-images/`. Read permission is used to sign short-lived image
URLs; the bucket itself stays private:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "ManageMarketplaceImages",
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:DeleteObject",
        "s3:GetObject"
      ],
      "Resource": "arn:aws:s3:::<BUCKET_NAME>/product-images/*"
    }
  ]
}
```

No browser or customer AWS credentials are needed. Sellers upload images
through the authenticated seller API. Admins review and approve or reject
submitted images and products. Customers see a product only when the product
is approved, active, and has at least one approved image. Presigned URLs are
temporary bearer links, so only images exposed by the approved catalog can be
read. Never hand these URLs out for pending/rejected submissions.

### 4. Create an EC2 instance role

Create an IAM role trusted by **EC2** and attach:

- `AmazonSSMManagedInstanceCore`
- An inline policy allowing ECR image pulls only from the two VeltrizKart repositories, access to only the deployment parameter and its KMS key, and S3 object read/write/delete under the product-image prefix.

This role lets the instance register with Session Manager, pull the private images, read the encrypted application configuration, and upload, sign reads, and delete product images in the one bucket prefix. Do not add SSH keys or open port 22 for this setup.

In the policy JSON editor, replace `<AWS_ACCOUNT_ID>` with your 12-digit account ID and `<SSM_KEY_ID>` with the key ID for the regional `aws/ssm` key shown in KMS. If that key is not listed yet, create the SecureString in Step 5 first, then return and finish this policy. Attach this policy to the EC2 role:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": "ecr:GetAuthorizationToken",
      "Resource": "*"
    },
    {
      "Effect": "Allow",
      "Action": [
        "ecr:BatchCheckLayerAvailability",
        "ecr:BatchGetImage",
        "ecr:GetDownloadUrlForLayer"
      ],
      "Resource": [
        "arn:aws:ecr:ap-south-1:<AWS_ACCOUNT_ID>:repository/veltrizkart-backend",
        "arn:aws:ecr:ap-south-1:<AWS_ACCOUNT_ID>:repository/veltrizkart-frontend"
      ]
    },
    {
      "Effect": "Allow",
      "Action": "ssm:GetParameter",
      "Resource": "arn:aws:ssm:ap-south-1:<AWS_ACCOUNT_ID>:parameter/veltrizkart/test/app-env"
    },
    {
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:DeleteObject",
        "s3:GetObject"
      ],
      "Resource": "arn:aws:s3:::<PRODUCT_IMAGE_BUCKET>/product-images/*"
    },
    {
      "Effect": "Allow",
      "Action": "kms:Decrypt",
      "Resource": "arn:aws:kms:ap-south-1:<AWS_ACCOUNT_ID>:key/<SSM_KEY_ID>",
      "Condition": {
        "StringEquals": {
          "kms:ViaService": "ssm.ap-south-1.amazonaws.com"
        }
      }
    }
  ]
}
```

### 5. Store application configuration

In Systems Manager → Parameter Store, create a **SecureString** named:

`/veltrizkart/test/app-env`

Use the AWS-managed `aws/ssm` KMS key. Its value is a dotenv-style set of lines, for example:

```dotenv
DATABASE_NAME=veltrizkart
DATABASE_USERNAME=veltrizkart
DATABASE_PASSWORD=<strong random alphanumeric password>
JWT_SECRET=<at least 64 random characters>
PUBLIC_APP_URL=https://your-choice.duckdns.org
DUCKDNS_DOMAIN=your-choice.duckdns.org
INITIAL_ADMIN_EMAIL=<your-admin-email>
INITIAL_ADMIN_PASSWORD=<unique password of 16-72 UTF-8 bytes>
CASHFREE_ENVIRONMENT=sandbox
CASHFREE_API_URL=https://sandbox.cashfree.com
CASHFREE_PAYOUT_ENVIRONMENT=sandbox
PRODUCT_IMAGE_STORAGE_PROVIDER=s3
PRODUCT_IMAGE_S3_BUCKET=<product-image-bucket>
PRODUCT_IMAGE_S3_REGION=ap-south-1
PRODUCT_IMAGE_PUBLIC_BASE_URL=https://<product-image-bucket>.s3.ap-south-1.amazonaws.com
SMTP_HOST=smtp-relay.brevo.com
SMTP_PORT=587
SMTP_AUTH=true
SMTP_STARTTLS=true
```

Add Cashfree sandbox, SMTP, and Geoapify values only if you intend to test
those integrations. Do not use live payment or payout credentials for this
pilot. Use a password manager to generate the database password, JWT secret,
and initial admin password. Never paste these values into chat or commit them.
After the first successful startup, verify the new administrator can sign in,
then remove `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` from the SSM
parameter and restart/redeploy. Do not reuse the seeded default admin account.

### 6. Create the GitHub OIDC provider and deploy role

In IAM → Identity providers, add an OpenID Connect provider:

- Provider URL: `https://token.actions.githubusercontent.com`
- Audience: `sts.amazonaws.com`

Create a role for web identity using that provider. Restrict its trust policy to the GitHub repository and the `test` environment, with audience `sts.amazonaws.com`. The subject condition should be:

```text
repo:OWNER/REPOSITORY:environment:test
```

Replace `OWNER/REPOSITORY` with the exact GitHub repository path. Do not use a wildcard subject.

When creating/editing the role's trust policy, use this template and replace both placeholders:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": {
        "Federated": "arn:aws:iam::<AWS_ACCOUNT_ID>:oidc-provider/token.actions.githubusercontent.com"
      },
      "Action": "sts:AssumeRoleWithWebIdentity",
      "Condition": {
        "StringEquals": {
          "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
          "token.actions.githubusercontent.com:sub": "repo:OWNER/REPOSITORY:environment:test"
        }
      }
    }
  ]
}
```

Attach this least-privilege permissions policy to the GitHub role, replacing the account and instance placeholders:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": "ecr:GetAuthorizationToken",
      "Resource": "*"
    },
    {
      "Effect": "Allow",
      "Action": [
        "ecr:BatchCheckLayerAvailability",
        "ecr:CompleteLayerUpload",
        "ecr:InitiateLayerUpload",
        "ecr:PutImage",
        "ecr:UploadLayerPart"
      ],
      "Resource": [
        "arn:aws:ecr:ap-south-1:<AWS_ACCOUNT_ID>:repository/veltrizkart-backend",
        "arn:aws:ecr:ap-south-1:<AWS_ACCOUNT_ID>:repository/veltrizkart-frontend"
      ]
    },
    {
      "Effect": "Allow",
      "Action": "ssm:SendCommand",
      "Resource": [
        "arn:aws:ssm:ap-south-1::document/AWS-RunShellScript",
        "arn:aws:ec2:ap-south-1:<AWS_ACCOUNT_ID>:instance/<EC2_INSTANCE_ID>"
      ]
    },
    {
      "Effect": "Allow",
      "Action": "ssm:GetCommandInvocation",
      "Resource": "*"
    }
  ]
}
```

Do not grant administrator access. The GitHub OIDC design follows [GitHub's AWS OIDC guidance](https://docs.github.com/en/actions/how-tos/secure-your-work/security-harden-deployments/oidc-in-aws).

### 7. Launch the EC2 instance

Use an AWS Ubuntu Server 24.04 LTS AMI, a 20 GB `gp3` root volume, and the EC2
role above. A `t3.small` may be memory-constrained for this all-in-one stack;
choose an instance size that the budget allows and verify memory/CPU during the
pilot. Confirm Session Manager shows the instance as online after it starts.
Ubuntu AWS AMIs generally include SSM Agent; see [AWS's supported preinstalled-agent
AMIs](https://docs.aws.amazon.com/systems-manager/latest/userguide/ami-preinstalled-agent.html).

Configure the security group with inbound TCP 80 and 443 only. Do not expose database, Redis, or backend ports. Attach the instance role rather than using access keys. Add this user data during launch to install Docker and Compose:

```bash
#!/bin/bash
set -euxo pipefail
apt-get update
DEBIAN_FRONTEND=noninteractive apt-get install -y docker.io docker-compose-v2 awscli
systemctl enable --now docker
```

Wait for the instance initialization and Session Manager registration before the first deployment.

### 8. Configure the GitHub `test` environment

In the repository's Settings → Environments, create an environment named `test`. Restrict deployments to the default `main` branch and add a required reviewer if available.

Add these **environment variables** (identifiers, not credentials):

| Variable | Value |
|---|---|
| `AWS_REGION` | `ap-south-1` |
| `AWS_ACCOUNT_ID` | Your 12-digit AWS account ID |
| `AWS_DEPLOY_ROLE_ARN` | ARN of the GitHub OIDC deploy role |
| `EC2_INSTANCE_ID` | The test EC2 instance ID |
| `PUBLIC_APP_URL` | `https://your-choice.duckdns.org` |
| `SSM_APP_CONFIG_PARAMETER` | `/veltrizkart/test/app-env` |

No AWS access-key secrets are required by the workflow.

## Deploy and verify

1. Push the tested code to `main` and wait for CI to pass.
2. In GitHub Actions, run **CI** on `main`, set `deploy_test` to `true`, and start the workflow.
3. The deployment job builds and pushes commit-tagged images, sends the Compose/Caddy configuration to EC2 through SSM, pulls the images, and waits for container health.
4. Caddy requests a public TLS certificate. Open `PUBLIC_APP_URL` after DNS has propagated. If the certificate is not ready yet, check the Caddy service logs in Systems Manager or the EC2 console.
5. Test the marketplace with test accounts and Cashfree sandbox only. The public backend health details remain hidden.

Normal pushes and pull requests never receive AWS OIDC permissions and never
deploy. The deployment job requires a manual dispatch, `deploy_test=true`, the
`main` branch, and successful CI jobs.

## Before any real production launch

The single-instance pilot above must not be used as evidence that the service is
production-ready. Before handling real customers or payments:

1. Move PostgreSQL to a managed, backed-up database and rehearse a restore.
2. Verify S3 bucket policy, IAM scope, and image-upload behavior. Newly
   uploaded images use S3; migrate legacy `/uploads/products/...` files and
   their database URLs to S3 before enabling S3 storage for an existing
   installation or replacing its EC2 Docker volume.
3. Decide on high availability, monitoring/alerts, patching, incident response,
   and a tested rollback/recovery plan.
4. Complete authenticated end-to-end customer, seller, admin, and courier
   tests, and approved Cashfree sandbox payment/refund/payout tests.
5. Configure verified production email and payment credentials via a secret
   manager, validate production CORS/DNS/HTTPS, and complete a security review.
6. Confirm the full recurring cost with the AWS Pricing Calculator. A resilient
   production setup is not guaranteed to fit a free tier or credits.

## Cleanup after the test

Back up anything you want to retain first. Then, in the AWS console:

1. Terminate the EC2 instance. Confirm its root EBS volume is deleted; remove any remaining EBS volumes and snapshots you created.
2. Delete both ECR repositories and their stored images.
3. Delete the product-image S3 bucket only after preserving any images you need.
4. Delete `/veltrizkart/test/app-env` from Parameter Store.
5. Delete the test security group if it is no longer used.
6. Remove the GitHub deploy role, EC2 role, and OIDC provider only if no other workflows or instances use them.
7. Review Billing → Bills and Cost Explorer for remaining resources, snapshots, IP addresses, or image storage.
8. Remove the DuckDNS hostname if you no longer need it.

The $5 budget notification does not terminate resources automatically. Verify cleanup rather than relying on credits or the alert.
