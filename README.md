# AWS Three-Tier Java Login App with Terraform

A small Java login web app deployed on a classic **three-tier AWS
architecture**, provisioned entirely with Terraform. Built by
**Aniruddha Mule** ([@aniruddham817](https://github.com/aniruddham817)) as a
DevOps learning project.

- **Tier 1 (web):** Application Load Balancer in public subnets
- **Tier 2 (app):** EC2 Auto Scaling Group in private subnets, running the
  Java app as a systemd service
- **Tier 3 (data):** RDS MySQL in isolated private subnets with no internet
  route

## Screenshots

![Java login app running locally](docs/screenshots/login-page.png)

*Java login app running locally.*

![Dashboard after login with the demo account, showing the serving instance](docs/screenshots/dashboard.png)

*Dashboard after login with the demo account, showing the serving instance.*

![Live /health response used by the ALB target group](docs/screenshots/health-check.png)

*Live /health response used by the ALB target group.*

![AWS three-tier architecture: ALB, private Auto Scaling app tier and private RDS](docs/screenshots/architecture.png)

*AWS three-tier architecture: ALB, private Auto Scaling app tier and private RDS.*

## Architecture

```mermaid
flowchart TB
    USER[User browser] -->|HTTP :80| ALB

    subgraph VPC["VPC 10.0.0.0/16"]
        subgraph PUB["Public subnets (2 AZs)"]
            ALB[Application Load Balancer]
            NAT[NAT Gateway]
        end
        subgraph APP["Private app subnets (2 AZs)"]
            EC2A[EC2 instance<br/>Java login app :8080]
            EC2B[EC2 instance<br/>Java login app :8080]
        end
        subgraph DB["Private DB subnets (2 AZs)"]
            RDS[(RDS MySQL 8.0<br/>:3306)]
        end
        IGW[Internet Gateway]
    end

    ALB -->|health check /health| EC2A
    ALB --> EC2B
    EC2A -->|MySQL, app SG only| RDS
    EC2B --> RDS
    EC2A -.->|outbound via NAT<br/>updates + S3 jar| NAT
    NAT --> IGW
    ALB --- IGW
```

Security groups are chained tier to tier: the internet can only reach the
ALB on port 80, the app instances only accept port 8080 from the ALB's
security group, and RDS only accepts port 3306 from the app security group.
There is no SSH access to the instances at all.

## Tech stack

| Layer | Tool |
|---|---|
| App | Java 17, JDK built-in `com.sun.net.httpserver` (no framework, no dependencies) |
| Build | Plain `javac` + `jar` (`build.sh`), optional multi-stage Dockerfile |
| Infrastructure | Terraform (>= 1.5) with the AWS provider (~> 5.0) |
| AWS | VPC, ALB, EC2 Auto Scaling Group, RDS MySQL, NAT Gateway, IAM |
| Instance setup | EC2 user-data script + systemd service |

## How it works

1. The user opens the ALB DNS name and is redirected to `/login`.
2. The login form posts to whichever app instance the ALB picks. Credentials
   are checked against the demo account configured through environment
   variables (`DEMO_USERNAME` / `DEMO_PASSWORD`, injected by Terraform into
   the systemd unit), and a random session token is set as an `HttpOnly`
   cookie.
3. `/dashboard` is only reachable with a valid session and shows the
   hostname of the instance that served the request, which makes load
   balancing across the ASG visible on refresh.
4. The ALB health-checks `GET /health` on every instance; the ASG uses ELB
   health checks, so an unhealthy instance is replaced automatically.
5. RDS MySQL sits in the data tier ready for user records. The demo app
   keeps its single account in memory to stay dependency-free; the database
   endpoint is passed to instances as `DB_HOST`/`DB_NAME`/`DB_USERNAME`
   environment variables so a JDBC-backed version can use it without
   infrastructure changes.

## Run the app locally

Requires JDK 17+.

```bash
./build.sh                 # compiles with javac, creates login-app.jar
./run.sh                   # http://localhost:8080  (demo / demo123)
```

Or with Docker:

```bash
docker build -t login-app .
docker run --rm -p 8080:8080 -e DEMO_PASSWORD=change-me login-app
```

## Deploy to AWS with Terraform

Prerequisites: Terraform >= 1.5, AWS credentials configured
(`aws configure` or environment variables), and an S3 bucket for the jar.

```bash
# 1. Build and upload the app jar
./build.sh
aws s3 mb s3://your-bucket
aws s3 cp login-app.jar s3://your-bucket/login-app.jar

# 2. Configure variables (passwords stay out of git)
cp terraform/terraform.tfvars.example terraform/terraform.tfvars
# edit terraform/terraform.tfvars: bucket URI + real passwords

# 3. Provision
cd terraform
cp backend.hcl.example backend.hcl   # fill in your S3 bucket + DynamoDB lock table
terraform init -backend-config=backend.hcl
terraform plan
terraform apply

# 4. Open the app
terraform output alb_dns_name
```

Log in with the `demo_username` / `demo_password` from your tfvars file.

Tear everything down when you are done (the NAT gateway and ALB bill hourly):

```bash
terraform destroy
```

### Notes and trade-offs

- **One NAT gateway** for both AZs keeps cost down for learning; production
  would run one per AZ.
- **`skip_final_snapshot = true`** and single-AZ RDS are learning-friendly
  settings, not production ones.
- The app jar is pulled from S3 at boot using an IAM instance profile with
  read-only S3 access - no keys are stored on the instances.
- HTTP only: adding HTTPS means an ACM certificate and a 443 listener on the
  ALB, which needs a domain name.

## Project structure

```text
.
|-- src/main/java/com/aniruddha/loginapp/
|   |-- Main.java        # HTTP server, routes, cookies
|   |-- AuthService.java # Demo account check + in-memory sessions
|   `-- Pages.java       # Login and dashboard HTML
|-- build.sh             # javac + jar packaging
|-- run.sh
|-- Dockerfile           # Multi-stage JDK build -> JRE runtime
`-- terraform/
    |-- providers.tf
    |-- variables.tf
    |-- main.tf          # VPC, subnets, SGs, ALB, ASG, RDS
    |-- user_data.sh.tpl # Instance boot script (Java + systemd)
    |-- outputs.tf
    `-- terraform.tfvars.example
```

## What I learned

- Designing a VPC properly: public/private subnet split across two AZs,
  route tables, an internet gateway for the public tier and a NAT gateway
  so private instances can fetch updates and the app jar without being
  reachable from the internet.
- Chaining security groups by reference instead of CIDR blocks, so each
  tier only trusts the tier in front of it and there is no SSH surface.
- How an ALB, target group health checks and an Auto Scaling Group work
  together to replace unhealthy instances without manual intervention.
- Writing Terraform as one readable module: variables with descriptions,
  sensitive values kept in a git-ignored tfvars file, `cidrsubnet` for
  subnet math, and outputs that tell you exactly where the app lives.
- Bootstrapping instances with user-data and systemd, and giving them an
  IAM instance profile instead of embedding AWS keys.
- Keeping the app dependency-free (JDK `HttpServer` only) so the whole
  build is `javac` + `jar` and the same artifact runs locally, in Docker
  and on EC2.

## Inspiration & Credits

This project was inspired by the three-tier AWS architecture concept in
DevOps-Project-01 from the
[DevOps-Projects](https://github.com/NotHarshhaa/DevOps-Projects) collection.
This is Aniruddha's own implementation, written from scratch for learning:
the Java application, Terraform code and boot script here are original and no
code or assets were copied from the original project. Credit to the original
author for the project concept.

## License

MIT. The demo credentials (`demo` / `demo123`) are for local testing only -
always set real values through environment variables / tfvars before
deploying anywhere reachable.
