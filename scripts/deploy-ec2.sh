#!/usr/bin/env bash
set -Eeuo pipefail

region="${1:?AWS region is required}"
account_id="${2:?AWS account ID is required}"
image_tag="${3:?Image tag is required}"
parameter_name="${4:?SSM parameter name is required}"
deploy_dir="/opt/veltrizkart"
env_file="${deploy_dir}/.env"
compose_file="${deploy_dir}/docker-compose.aws.yml"

export AWS_REGION="$region"
export AWS_DEFAULT_REGION="$region"
export AWS_ACCOUNT_ID="$account_id"
export ECR_REGISTRY="${account_id}.dkr.ecr.${region}.amazonaws.com"
export IMAGE_TAG="$image_tag"

aws ssm get-parameter \
  --name "$parameter_name" \
  --with-decryption \
  --query 'Parameter.Value' \
  --output text > "${env_file}.new"
chmod 600 "${env_file}.new"
mv "${env_file}.new" "$env_file"

aws ecr get-login-password --region "$region" \
  | docker login --username AWS --password-stdin "$ECR_REGISTRY"
trap 'docker logout "$ECR_REGISTRY" >/dev/null 2>&1 || true' EXIT

docker compose --env-file "$env_file" --file "$compose_file" pull
docker compose --env-file "$env_file" --file "$compose_file" up \
  --detach --remove-orphans --wait --wait-timeout 180
docker compose --env-file "$env_file" --file "$compose_file" exec \
  --no-TTY backend curl --fail --silent --show-error http://127.0.0.1:8081/actuator/health
docker compose --env-file "$env_file" --file "$compose_file" ps
