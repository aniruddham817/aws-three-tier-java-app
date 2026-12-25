output "alb_dns_name" {
  description = "Open this in a browser to reach the app."
  value       = "http://${aws_lb.main.dns_name}"
}

output "vpc_id" {
  description = "ID of the VPC."
  value       = aws_vpc.main.id
}

output "asg_name" {
  description = "Name of the app-tier Auto Scaling Group."
  value       = aws_autoscaling_group.app.name
}

output "rds_endpoint" {
  description = "RDS MySQL endpoint (reachable only from the app tier)."
  value       = aws_db_instance.main.endpoint
}
