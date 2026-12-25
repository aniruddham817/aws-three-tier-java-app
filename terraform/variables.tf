variable "aws_region" {
  description = "AWS region for all resources."
  type        = string
  default     = "ap-south-1"
}

variable "project_name" {
  description = "Short name used as a prefix for resource names and tags."
  type        = string
  default     = "three-tier-login"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "availability_zones" {
  description = "Two AZs: public, private-app and private-db subnets are created in each."
  type        = list(string)
  default     = ["ap-south-1a", "ap-south-1b"]
}

variable "instance_type" {
  description = "EC2 instance type for the application tier."
  type        = string
  default     = "t3.micro"
}

variable "asg_min_size" {
  description = "Minimum number of app instances."
  type        = number
  default     = 2
}

variable "asg_max_size" {
  description = "Maximum number of app instances."
  type        = number
  default     = 4
}

variable "asg_desired_capacity" {
  description = "Desired number of app instances."
  type        = number
  default     = 2
}

variable "app_port" {
  description = "Port the Java app listens on."
  type        = number
  default     = 8080
}

variable "app_jar_s3_uri" {
  description = "S3 URI of login-app.jar (s3://bucket/key). Instances download it at boot; leave empty to boot without the app for infrastructure testing."
  type        = string
  default     = ""
}

variable "demo_username" {
  description = "Demo login username passed to the app."
  type        = string
  default     = "demo"
}

variable "demo_password" {
  description = "Demo login password passed to the app. Set a real value in terraform.tfvars; never commit it."
  type        = string
  sensitive   = true
}

variable "db_name" {
  description = "Name of the MySQL database created in RDS."
  type        = string
  default     = "loginapp"
}

variable "db_username" {
  description = "Master username for the RDS MySQL instance."
  type        = string
  default     = "appadmin"
}

variable "db_password" {
  description = "Master password for RDS. Set it in terraform.tfvars; never commit it."
  type        = string
  sensitive   = true
}

variable "db_instance_class" {
  description = "RDS instance class."
  type        = string
  default     = "db.t3.micro"
}
