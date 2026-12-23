# ⭐ LoyaltyUP

Plugin ឡើងកម្រិតដោយបំពេញ **mission** ជំនួសការប្រើលុយ សម្រាប់ server **LoyaltyMC**។

## ✨ លក្ខណៈពិសេស

- Mission ផ្សេងៗគ្នាតាមកម្រិតនីមួយៗ
- កែ mission ក្នុង `levels.yml` ដោយមិនប៉ះកូដ
- រង្វាន់ពេលឡើងកម្រិត
- ចំនួន mission reset ពេលឡើងកម្រិត
- XP level reset ទៅ 0 (សម្រាប់កម្រិតដែលមាន mission XP)
- ប្លុកដែលអ្នកលេងដាក់ខ្លួនឯង កាប់វិញមិនរាប់
- Creative mode មិនរាប់ការកាប់ សម្លាប់ ឬស្ទូចត្រី

## 📋 តម្រូវការ

- Paper **1.21.11**
- Java **21**

## 📥 ការដំឡើង

1. ចូល **Actions** ក្នុង repository នេះ ហើយបើក build ដែលជោគជ័យ ✅
2. ទាញយក **LoyaltyUP** រួចពន្លាយ `.zip`
3. ដាក់ `LoyaltyUP-1.0.jar` ក្នុង folder `plugins`
4. Restart server

## 💬 Commands

| Command | ការងារ | អ្នកប្រើ |
|---|---|---|
| `/loyaltyup` | មើល mission ឬឡើងកម្រិតពេលធ្វើគ្រប់ | អ្នកលេងទាំងអស់ |
| `/loyaltyup reload` | ផ្ទុក `levels.yml` ឡើងវិញ | OP (`loyaltyup.admin`) |

## ⚙️ ការកែ Mission

បើកហ្វាល់ `plugins/LoyaltyUP/levels.yml`៖

```yaml
levels:
  1:
    name: "Level 1"
    missions:
      wood:
        label: "Chop wood"
        type: BREAK
        targets: ["*_LOG"]
        amount: 50
    rewards:
      - "give %player% diamond 5"
```

| Type | អត្ថន័យ | ឧទាហរណ៍ targets |
|---|---|---|
| `BREAK` | កាប់ ឬជីកប្លុក | `STONE`, `"*_LOG"` |
| `KILL` | សម្លាប់ mob | `ZOMBIE`, `SKELETON` |
| `FISH` | ស្ទូចបានត្រី | `COD`, `SALMON` |
| `XP_LEVEL` | ត្រូវមាន XP level | មិនត្រូវការ |

**ចំណាំ**

- ប្រើ space កុំប្រើ Tab
- លេខកម្រិតត្រូវតៗគ្នា (1, 2, 3...)
- `%player%` ជំនួសដោយឈ្មោះអ្នកលេង
- កែរួច វាយ `/loyaltyup reload`

## 💾 ទិន្នន័យអ្នកលេង

កម្រិត និងវឌ្ឍនភាពរក្សាទុកក្នុង `plugins/LoyaltyUP/data.yml`។ កុំលុបហ្វាល់នេះ។
