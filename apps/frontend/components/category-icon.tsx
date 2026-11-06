import {
  Baby,
  BookOpen,
  Briefcase,
  Camera,
  Coffee,
  Dumbbell,
  Flower2,
  Gamepad2,
  Gem,
  Heart,
  Home,
  Laptop,
  Music,
  PawPrint,
  Shirt,
  Smartphone,
  Sparkles,
  Store,
  Utensils,
  Watch,
  type LucideIcon,
} from 'lucide-react';

export const CATEGORY_ICON_OPTIONS: { name: string; label: string; icon: LucideIcon }[] = [
  { name: 'Store', label: 'Store', icon: Store },
  { name: 'Shirt', label: 'Fashion', icon: Shirt },
  { name: 'Smartphone', label: 'Electronics', icon: Smartphone },
  { name: 'Home', label: 'Home', icon: Home },
  { name: 'BookOpen', label: 'Books', icon: BookOpen },
  { name: 'Utensils', label: 'Kitchen', icon: Utensils },
  { name: 'Sparkles', label: 'Beauty', icon: Sparkles },
  { name: 'Heart', label: 'Wellness', icon: Heart },
  { name: 'Flower2', label: 'Flowers', icon: Flower2 },
  { name: 'Camera', label: 'Photography', icon: Camera },
  { name: 'Gamepad2', label: 'Gaming', icon: Gamepad2 },
  { name: 'Dumbbell', label: 'Fitness', icon: Dumbbell },
  { name: 'Baby', label: 'Baby', icon: Baby },
  { name: 'PawPrint', label: 'Pets', icon: PawPrint },
  { name: 'Watch', label: 'Accessories', icon: Watch },
  { name: 'Briefcase', label: 'Business', icon: Briefcase },
  { name: 'Gem', label: 'Jewelry', icon: Gem },
  { name: 'Music', label: 'Music', icon: Music },
  { name: 'Laptop', label: 'Computers', icon: Laptop },
  { name: 'Coffee', label: 'Food & drink', icon: Coffee },
];

const CATEGORY_ICONS = Object.fromEntries(
  CATEGORY_ICON_OPTIONS.map(({ name, icon }) => [name, icon]),
) as Record<string, LucideIcon>;

export function CategoryIcon({
  name,
  size = 24,
}: {
  name?: string;
  size?: number;
}) {
  const Icon = name ? CATEGORY_ICONS[name] ?? Store : Store;
  return <Icon size={size} aria-hidden="true" />;
}
