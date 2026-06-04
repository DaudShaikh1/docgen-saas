#!/bin/bash
echo "Initializing LocalStack S3..."
awslocal s3 mb s3://docgen-local
awslocal s3api put-bucket-cors --bucket docgen-local --cors-configuration '{
  "CORSRules": [{
    "AllowedOrigins": ["*"],
    "AllowedMethods": ["GET", "PUT", "POST", "DELETE"],
    "AllowedHeaders": ["*"]
  }]
}'
echo "S3 bucket [docgen-local] ready."
