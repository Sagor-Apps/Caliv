# GitHub দিয়ে Caliv Release APK তৈরি করার নিয়ম

কম্পিউটার ছাড়াই সরাসরি GitHub থেকে **Signed Release APK** এবং **AAB** তৈরি করার জন্য সব কনফিগারেশন যুক্ত করা হয়েছে।

---

## ১. প্রয়োজনীয় ৩টি GitHub Secret

আপনার GitHub রিপোজিটরিতে **Settings → Secrets and variables → Actions → New repository secret** এ গিয়ে নিচের ঠিক এই ৩টি নামে Secret যুক্ত করুন:

| Secret Name | মান (Value) |
|---|---|
| `KEYSTORE_BASE64` | আপনার `.jks` কী-স্টোর ফাইলের Base64 টেক্সট (`keyAlias` অবশ্যই `upload` হতে হবে) |
| `STORE_PASSWORD` | কী-স্টোর পাসওয়ার্ড |
| `KEY_PASSWORD` | কী পাসওয়ার্ড (সাধারণত `STORE_PASSWORD` এর মতোই হয়) |

> **গুরুত্বপূর্ণ:** `app/build.gradle.kts` অনুযায়ী আপনার কী-স্টোরের alias অবশ্যই **`upload`** হতে হবে।

---

## ২. মোবাইল দিয়ে Keystore (`.jks`) ও `KEYSTORE_BASE64` তৈরি করা (যদি আগে থেকে না থাকে)

মোবাইল ব্রাউজারে ফ্রি [Google Cloud Shell](https://shell.cloud.google.com/) অথবা Android-এ **Termux** (`pkg install openjdk-17`) ওপেন করে নিচের কমান্ড চালান:

```bash
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

পাসওয়ার্ড ও তথ্য দেওয়ার পর ফাইলটিকে Base64 টেক্সটে রূপান্তর করুন:

```bash
base64 -w 0 my-upload-key.jks
```

আউটপুটের পুরো Base64 টেক্সটটি কপি করে GitHub-এ `KEYSTORE_BASE64` সিক্রেটে পেস্ট করুন (এবং `my-upload-key.jks` ফাইলটি আপনার Google Drive-এ নিরাপদে সেভ রাখুন)।

---

## ৩. Release APK বিল্ড ও ডাউনলোড করা

1. GitHub রিপোজিটরির **Actions** ট্যাবে যান।
2. বাম দিক থেকে **Build Release APK** সিলেক্ট করে **Run workflow** বাটনে চাপ দিন।
   - শুধু ডাউনলোডযোগ্য APK চাইলে `release_tag` ফাঁকা রেখেই চালান।
   - GitHub Releases পেজে পাবলিশ করতে চাইলে `release_tag` ঘরে যেমন `v1.0.2` লিখে চালান (অথবা `v1.0.2` ট্যাগ পুশ করুন)।
3. কাজ শেষ হলে ওই Workflow Run-এর নিচে **Artifacts** সেকশন থেকে `Caliv-v1.0.2-release` ডাউনলোড করলেই ভেতরে **Signed Release APK** ও **AAB** পেয়ে যাবেন।
